package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.common.Access;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.OrderVo;
import com.qinghe.paycloud.dto.StoreDtos.PaymentSimulateReq;
import com.qinghe.paycloud.dto.StoreDtos.PaymentVo;
import com.qinghe.paycloud.entity.Payment;
import com.qinghe.paycloud.mapper.PaymentMapper;
import com.qinghe.paycloud.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 模拟支付：不接真实支付渠道，支付单落 payments 表，由收银员触发模拟渠道回调结果。
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentMapper paymentMapper;
    private final OrderService orderService;

    public PaymentController(PaymentMapper paymentMapper, OrderService orderService) {
        this.paymentMapper = paymentMapper;
        this.orderService = orderService;
    }

    @GetMapping("/{id}")
    public Result<PaymentVo> get(@PathVariable String id) {
        CurrentUser current = Access.require();
        Payment payment = paymentMapper.selectById(id);
        if (payment == null || !current.tenantId().equals(payment.getTenantId())) {
            throw new BizException(30040, "支付单不存在");
        }
        return Result.ok(new PaymentVo(payment.getId(), payment.getOrderId(),
                com.qinghe.paycloud.service.OrderAssembler.toClientMethod(payment.getPayMethod()),
                payment.getAmount(), payment.getStatus(),
                TimeUtil.fmt(payment.getPaidAt()), TimeUtil.fmt(payment.getCreatedAt())));
    }

    @PostMapping("/{id}/simulate")
    public Result<OrderVo> simulate(@PathVariable String id,
                                    @RequestBody(required = false) PaymentSimulateReq req) {
        return Result.ok(orderService.simulatePayment(id, req));
    }
}
