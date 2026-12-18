package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.dto.AdminReportDtos.*;
import com.qinghe.paycloud.entity.Refund;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.mapper.RefundMapper;
import com.qinghe.paycloud.mapper.StoreOrderMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 报表分析（后台只读）：基于 orders 的 SUCCESS/REFUNDED 聚合，按天与按支付方式统计。
 * 不依赖 Refund/其他模块实体，租户隔离由 TenantLineInnerInterceptor 在 SQL 层强制注入。
 * 管理员 store_id 可空 = 全租户；数据范围（REGION/门店）在其他模块实现，本模块按租户聚合。
 */
@Service
public class AdminReportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    /** 单次查询最大跨度（天），防止超长区间按天循环导致内存/性能问题。 */
    private static final long MAX_RANGE_DAYS = 366;

    private final StoreOrderMapper orderMapper;
    private final RefundMapper refundMapper;
    private final AuditService auditService;

    public AdminReportService(StoreOrderMapper orderMapper, RefundMapper refundMapper, AuditService auditService) {
        this.orderMapper = orderMapper;
        this.refundMapper = refundMapper;
        this.auditService = auditService;
    }

    /** 校验日期并返回 [start, end]，默认近7天（含今日）。非法/倒置/超长抛业务错误 10001。 */
    private LocalDate[] resolveRange(String startDate, String endDate) {
        LocalDate end = endDate == null || endDate.isBlank() ? LocalDate.now() : parseDate(endDate, "endDate");
        LocalDate start = startDate == null || startDate.isBlank() ? end.minusDays(6) : parseDate(startDate, "startDate");
        if (start.isAfter(end)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "开始日期不能晚于结束日期");
        }
        if (start.until(end, java.time.temporal.ChronoUnit.DAYS) > MAX_RANGE_DAYS) {
            throw new BizException(ErrorCode.BAD_REQUEST, "查询跨度不能超过 " + MAX_RANGE_DAYS + " 天");
        }
        return new LocalDate[]{start, end};
    }

    private LocalDate parseDate(String s, String field) {
        try {
            return LocalDate.parse(s.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            throw new BizException(ErrorCode.BAD_REQUEST, field + " 日期格式非法，应为 yyyy-MM-dd");
        }
    }

    /** 概览：汇总 + 按天 + 按支付方式。成功口径含 SUCCESS/PARTIAL_REFUNDED；退款额按 refunds 实际合计。 */
    public OverviewVo overview(String startDate, String endDate) {
        LocalDate[] range = resolveRange(startDate, endDate);
        LocalDate start = range[0], end = range[1];

        List<StoreOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .ge(StoreOrder::getCreatedAt, start.atStartOfDay())
                .le(StoreOrder::getCreatedAt, end.atTime(23, 59, 59))
                .in(StoreOrder::getStatus, "SUCCESS", "PARTIAL_REFUNDED", "REFUNDED"));

        // 按天聚合容器
        Map<String, DayAgg> byDay = new LinkedHashMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            byDay.put(d.format(DATE_FMT), new DayAgg());
        }
        Map<String, DayAgg> methodAgg = new LinkedHashMap<>();

        // 退款按订单汇总实际金额（部分退款只算已退部分）；按退款单创建时间归入对应日期
        List<Refund> refunds = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .ge(Refund::getCreatedAt, start.atStartOfDay())
                .le(Refund::getCreatedAt, end.atTime(23, 59, 59)));
        Map<String, Long> refundByOrder = new HashMap<>();
        for (Refund r : refunds) {
            refundByOrder.merge(r.getOrderId(), nvl(r.getAmount()), Long::sum);
        }

        long successCount = 0, paidAmount = 0, refundCount = refunds.size(), refundAmount = 0;
        // 退款额按天：一笔退款单计入其创建当天
        for (Refund r : refunds) {
            String day = r.getCreatedAt() == null ? "" : r.getCreatedAt().toLocalDate().format(DATE_FMT);
            DayAgg agg = byDay.get(day);
            if (agg != null) { agg.refundCount++; agg.refundAmount += nvl(r.getAmount()); }
            refundAmount += nvl(r.getAmount());
        }
        // 成功订单：SUCCESS / PARTIAL_REFUNDED 计入成功笔数与支付金额（原订单金额）
        // REFUNDED（全额退款）不计入成功，其退款额已由 refunds 统计（历史无退款单则回退按整单计）
        for (StoreOrder o : orders) {
            long amt = nvl(o.getAmount());
            String day = o.getCreatedAt() == null ? "" : o.getCreatedAt().toLocalDate().format(DATE_FMT);
            DayAgg agg = byDay.get(day);
            String st = o.getStatus() == null ? "" : o.getStatus();
            if ("REFUNDED".equals(st)) {
                // 兼容历史数据：全额退款订单若无对应 refunds 记录，按整单补计退款额，避免丢数
                if (!refundByOrder.containsKey(o.getId())) {
                    refundCount++;
                    refundAmount += amt;
                    if (agg != null) { agg.refundCount++; agg.refundAmount += amt; }
                }
                continue;
            }
            // SUCCESS / PARTIAL_REFUNDED 均算成功交易，金额用原订单实付
            successCount++;
            paidAmount += amt;
            if (agg != null) { agg.orderCount++; agg.paidAmount += amt; }
            String method = o.getPayMethod() == null ? "UNKNOWN" : o.getPayMethod();
            methodAgg.computeIfAbsent(method, k -> new DayAgg()).add(1, amt);
        }

        List<DailyVo> daily = new ArrayList<>();
        for (Map.Entry<String, DayAgg> e : byDay.entrySet()) {
            DayAgg a = e.getValue();
            daily.add(new DailyVo(e.getKey(), a.orderCount, a.paidAmount, a.refundCount, a.refundAmount,
                    a.paidAmount - a.refundAmount));
        }
        List<MethodVo> methods = methodAgg.entrySet().stream()
                .filter(e -> List.of("SCAN", "CARD", "BALANCE").contains(e.getKey()))
                .map(e -> new MethodVo(e.getKey(), e.getValue().orderCount, e.getValue().paidAmount))
                .sorted(Comparator.comparing(MethodVo::method))
                .toList();

        SummaryVo summary = new SummaryVo(successCount, paidAmount, refundCount, refundAmount, paidAmount - refundAmount);
        return new OverviewVo(summary, daily, methods, start.format(DATE_FMT), end.format(DATE_FMT));
    }

    /** 导出 CSV（按天明细），并写审计日志。权限由 Controller @RequirePermission 强制。 */
    public String exportCsv(String startDate, String endDate) {
        OverviewVo vo = overview(startDate, endDate);
        StringBuilder sb = new StringBuilder();
        sb.append("日期,成功订单数,实收金额(分),退款笔数,退款金额(分),净额(分)\n");
        for (DailyVo d : vo.daily()) {
            sb.append(d.date()).append(',')
                    .append(d.orderCount()).append(',')
                    .append(d.paidAmount()).append(',')
                    .append(d.refundCount()).append(',')
                    .append(d.refundAmount()).append(',')
                    .append(d.netAmount()).append('\n');
        }
        auditService.record("REPORT_EXPORT", "report", "daily",
                Map.of("startDate", vo.startDate(), "endDate", vo.endDate()));
        return sb.toString();
    }

    private static long nvl(Long v) { return v == null ? 0L : v; }

    private static class DayAgg {
        long orderCount;
        long paidAmount;
        long refundCount;
        long refundAmount;
        void add(int c, long a) { orderCount += c; paidAmount += a; }
    }
}
