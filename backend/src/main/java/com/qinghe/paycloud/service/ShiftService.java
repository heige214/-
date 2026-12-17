package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.common.Access;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.ConfirmShiftReq;
import com.qinghe.paycloud.dto.StoreDtos.CurrentShiftVo;
import com.qinghe.paycloud.dto.StoreDtos.DailyMethodVo;
import com.qinghe.paycloud.dto.StoreDtos.DailySummaryVo;
import com.qinghe.paycloud.dto.StoreDtos.OrderVo;
import com.qinghe.paycloud.dto.StoreDtos.ShiftInfoVo;
import com.qinghe.paycloud.dto.StoreDtos.ShiftRecordVo;
import com.qinghe.paycloud.dto.StoreDtos.ShiftSummaryVo;
import com.qinghe.paycloud.entity.Shift;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.entity.SysUser;
import com.qinghe.paycloud.mapper.ShiftMapper;
import com.qinghe.paycloud.mapper.StoreOrderMapper;
import com.qinghe.paycloud.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class ShiftService {

    private final ShiftMapper shiftMapper;
    private final StoreOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final OrderAssembler assembler;
    private final AuditService auditService;

    public ShiftService(ShiftMapper shiftMapper, StoreOrderMapper orderMapper,
                        SysUserMapper userMapper, OrderAssembler assembler, AuditService auditService) {
        this.shiftMapper = shiftMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.assembler = assembler;
        this.auditService = auditService;
    }

    /** 当前班次 + 实时汇总 + 当班订单明细 */
    public CurrentShiftVo current() {
        CurrentUser current = Access.requirePerm("shift:summary:view", "无查看当班汇总权限");
        Shift active = findOpenShift(current);
        if (active == null) {
            return new CurrentShiftVo(null, new ShiftSummaryVo(0, 0, 0), List.of());
        }
        SysUser cashier = userMapper.selectById(active.getCashierId());
        String cashierName = cashier == null ? "未知" : cashier.getRealName();
        List<StoreOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getTenantId, current.tenantId())
                .eq(StoreOrder::getShiftId, active.getId())
                .in(StoreOrder::getStatus, List.of("SUCCESS", "REFUNDED"))
                .orderByDesc(StoreOrder::getCreatedAt)
                .orderByDesc(StoreOrder::getId));
        long received = 0;
        long refund = 0;
        for (StoreOrder o : orders) {
            if ("SUCCESS".equals(o.getStatus())) {
                received += o.getPaidAmount();
            } else if ("REFUNDED".equals(o.getStatus())) {
                refund += o.getPaidAmount();
            }
        }
        List<OrderVo> vos = assembler.toVos(orders);
        ShiftInfoVo info = new ShiftInfoVo(active.getId(), active.getCashierId(), cashierName,
                TimeUtil.fmt(active.getStartAt()), orders.size());
        return new CurrentShiftVo(info, new ShiftSummaryVo(orders.size(), received, refund), vos);
    }

    /** 交班记录（CLOSED，读取交班快照） */
    public List<ShiftRecordVo> history() {
        CurrentUser current = Access.requirePerm("shift:summary:view", "无查看交班记录权限");
        List<Shift> shifts = shiftMapper.selectList(new LambdaQueryWrapper<Shift>()
                .eq(Shift::getTenantId, current.tenantId())
                .eq(Shift::getStoreId, current.storeId())
                .eq(Shift::getStatus, "CLOSED")
                .orderByDesc(Shift::getConfirmedAt)
                .orderByDesc(Shift::getStartAt));
        if (shifts.isEmpty()) {
            return List.of();
        }
        Map<String, String> names = new HashMap<>();
        List<String> userIds = shifts.stream()
                .flatMap(s -> java.util.stream.Stream.of(s.getCashierId(), s.getConfirmedBy()))
                .filter(id -> id != null && !id.isBlank()).distinct().toList();
        if (!userIds.isEmpty()) {
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                names.put(u.getId(), u.getRealName());
            }
        }
        List<ShiftRecordVo> result = new ArrayList<>();
        for (Shift sh : shifts) {
            result.add(new ShiftRecordVo(
                    sh.getId(),
                    sh.getStartAt() == null ? "" : TimeUtil.fmtDate(sh.getStartAt().toLocalDate()),
                    names.getOrDefault(sh.getCashierId(), "未知"),
                    sh.getOrderCount() == null ? 0 : sh.getOrderCount(),
                    sh.getReceivedAmount() == null ? 0 : sh.getReceivedAmount(),
                    sh.getRefundAmount() == null ? 0 : sh.getRefundAmount(),
                    sh.getCountedAmount() == null ? 0 : sh.getCountedAmount(),
                    sh.getDifferenceAmount() == null ? 0 : sh.getDifferenceAmount(),
                    names.getOrDefault(sh.getConfirmedBy(), sh.getConfirmedBy() == null ? "" : sh.getConfirmedBy()),
                    TimeUtil.fmt(sh.getConfirmedAt())
            ));
        }
        return result;
    }

    /** 日结明细：按天汇总各支付方式的已支付订单笔数/金额（退款单列） */
    public List<DailySummaryVo> dailySummary() {
        CurrentUser current = Access.requirePerm("shift:summary:view", "无查看日结明细权限");
        List<StoreOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getTenantId, current.tenantId())
                .eq(StoreOrder::getStoreId, current.storeId())
                .orderByDesc(StoreOrder::getCreatedAt));
        Map<LocalDate, DayAcc> days = new TreeMap<>((a, b) -> b.compareTo(a));
        for (StoreOrder o : orders) {
            LocalDate date = o.getCreatedAt().toLocalDate();
            DayAcc acc = days.computeIfAbsent(date, k -> new DayAcc());
            if ("SUCCESS".equals(o.getStatus())) {
                acc.totalCount++;
                acc.totalAmount += o.getPaidAmount();
                switch (o.getPayMethod()) {
                    case "SCAN" -> {
                        acc.scan.count++;
                        acc.scan.amount += o.getPaidAmount();
                    }
                    case "CARD" -> {
                        acc.card.count++;
                        acc.card.amount += o.getPaidAmount();
                    }
                    case "BALANCE" -> {
                        acc.balance.count++;
                        acc.balance.amount += o.getPaidAmount();
                    }
                    default -> {
                    }
                }
            } else if ("REFUNDED".equals(o.getStatus())) {
                acc.refundCount++;
                acc.refundAmount += o.getPaidAmount();
            }
        }
        List<DailySummaryVo> result = new ArrayList<>();
        for (Map.Entry<LocalDate, DayAcc> e : days.entrySet()) {
            DayAcc a = e.getValue();
            result.add(new DailySummaryVo(
                    TimeUtil.fmtDate(e.getKey()),
                    new DailyMethodVo(a.scan.count, a.scan.amount),
                    new DailyMethodVo(a.card.count, a.card.amount),
                    new DailyMethodVo(a.balance.count, a.balance.amount),
                    a.totalCount, a.totalAmount, a.refundCount, a.refundAmount
            ));
        }
        return result;
    }

    /** 确认交班：当班收银员本人（店员持 shift:close:confirm，店长只读）；写交班快照、状态 CLOSED */
    @Transactional
    public ShiftRecordVo confirm(String shiftId, ConfirmShiftReq req) {
        CurrentUser current = Access.requirePerm("shift:close:confirm", "仅当班收银员本人可确认交班");
        // 先锁班次再汇总订单，避免交班快照落库后仍有收款把该班次改成已支付
        Shift shift = shiftMapper.selectByIdForUpdate(shiftId);
        if (shift == null || !current.tenantId().equals(shift.getTenantId())
                || !current.storeId().equals(shift.getStoreId())) {
            throw new BizException(30020, "当前没有进行中的班次");
        }
        if (!"OPEN".equals(shift.getStatus())) {
            throw new BizException(30020, "该班次已交班");
        }
        if (!current.userId().equals(shift.getCashierId())) {
            throw new BizException(20003, "仅当班收银员本人可确认交班");
        }
        long counted = req.countedAmount();
        List<StoreOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getTenantId, current.tenantId())
                .eq(StoreOrder::getShiftId, shift.getId()));
        long received = 0;
        long refund = 0;
        for (StoreOrder o : orders) {
            if ("SUCCESS".equals(o.getStatus())) {
                received += o.getPaidAmount();
            } else if ("REFUNDED".equals(o.getStatus())) {
                refund += o.getPaidAmount();
            }
        }
        long net = received - refund;
        long difference = counted - net;
        LocalDateTime now = LocalDateTime.now();
        shift.setStatus("CLOSED");
        shift.setEndAt(now);
        shift.setOrderCount(orders.size());
        shift.setReceivedAmount(received);
        shift.setRefundAmount(refund);
        shift.setCountedAmount(counted);
        shift.setDifferenceAmount(difference);
        shift.setConfirmedBy(current.userId());
        shift.setConfirmedAt(now);
        shiftMapper.updateById(shift);
        auditService.record("SHIFT_CLOSE", "shift", shift.getId(),
                Map.of("counted", counted, "difference", difference, "orders", orders.size()));

        SysUser cashier = userMapper.selectById(shift.getCashierId());
        return new ShiftRecordVo(
                shift.getId(),
                shift.getStartAt() == null ? "" : TimeUtil.fmtDate(shift.getStartAt().toLocalDate()),
                cashier == null ? "未知" : cashier.getRealName(),
                orders.size(), received, refund, counted, difference,
                current.realName(), TimeUtil.fmt(now)
        );
    }

    private Shift findOpenShift(CurrentUser current) {
        return shiftMapper.selectOne(new LambdaQueryWrapper<Shift>()
                .eq(Shift::getTenantId, current.tenantId())
                .eq(Shift::getStoreId, current.storeId())
                .eq(Shift::getStatus, "OPEN")
                .orderByDesc(Shift::getStartAt)
                .last("limit 1"));
    }

    private static final class Stat {
        int count;
        long amount;
    }

    private static final class DayAcc {
        final Stat scan = new Stat();
        final Stat card = new Stat();
        final Stat balance = new Stat();
        int totalCount;
        long totalAmount;
        int refundCount;
        long refundAmount;
    }
}
