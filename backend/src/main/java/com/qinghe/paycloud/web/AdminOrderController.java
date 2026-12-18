package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.AdminOrderDtos.*;
import com.qinghe.paycloud.service.AdminOrderService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 交易中心（后台统一订单视图）。全部新增，不改门店端 /orders 接口。
 * 权限点：transaction:order:view / transaction:order:detail / order:event:view / refund:view / refund:initiate。
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminOrderController {

    private final AdminOrderService service;

    public AdminOrderController(AdminOrderService service) {
        this.service = service;
    }

    /** 订单列表（筛选 + 分页 + 概览统计） */
    @GetMapping("/orders")
    @RequirePermission("transaction:order:view")
    public Result<OrderListVo> listOrders(OrderQuery query) {
        return Result.ok(service.listOrders(query));
    }

    /** 订单详情 */
    @GetMapping("/orders/{id}")
    @RequirePermission("transaction:order:detail")
    public Result<OrderDetailVo> detail(@PathVariable String id) {
        return Result.ok(service.detail(id));
    }

    /** 订单事件 / 回调日志 */
    @GetMapping("/orders/{id}/events")
    @RequirePermission("order:event:view")
    public Result<List<EventVo>> events(@PathVariable String id) {
        return Result.ok(service.events(id));
    }

    /** 退款单列表 */
    @GetMapping("/refunds")
    @RequirePermission("refund:view")
    public Result<RefundListVo> listRefunds(RefundQuery query) {
        return Result.ok(service.listRefunds(query));
    }

    /** 发起退款（部分或全额），资金动作需强权限 */
    @PostMapping("/refunds")
    @RequirePermission("refund:initiate")
    public Result<RefundResultVo> refund(@RequestBody RefundReq req) {
        return Result.ok(service.refund(req));
    }

    /** 按当前筛选条件导出全量订单明细 CSV（复用查看权限，服务端全量生成，不受分页限制） */
    @GetMapping(value = "/orders/export", produces = "text/csv;charset=UTF-8")
    @RequirePermission("transaction:order:view")
    public String exportOrders(OrderQuery query) {
        return service.exportOrdersCsv(query);
    }
}
