package com.qinghe.paycloud.web;

import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.StoreDtos.CreateOrderReq;
import com.qinghe.paycloud.dto.StoreDtos.OrderVo;
import com.qinghe.paycloud.dto.StoreDtos.RefundReq;
import com.qinghe.paycloud.dto.StoreDtos.RefundResult;
import com.qinghe.paycloud.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Result<List<OrderVo>> list() {
        return Result.ok(orderService.listOrders());
    }

    @PostMapping
    public Result<OrderVo> create(@RequestBody CreateOrderReq req) {
        return Result.ok(orderService.createOrder(req));
    }

    @PostMapping("/{id}/refund")
    public Result<RefundResult> refund(@PathVariable String id, @RequestBody(required = false) RefundReq req) {
        return Result.ok(orderService.refund(id, req));
    }

    @PostMapping("/{id}/refund/approve")
    public Result<OrderVo> approveRefund(@PathVariable String id) {
        return Result.ok(orderService.approveRefund(id));
    }

    @PostMapping("/{id}/refund/reject")
    public Result<OrderVo> rejectRefund(@PathVariable String id, @RequestBody(required = false) RefundReq req) {
        return Result.ok(orderService.rejectRefund(id, req));
    }
}
