package com.qinghe.paycloud.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qinghe.paycloud.entity.Payment;

public interface PaymentMapper extends BaseMapper<Payment> {

    /** 加行锁读取支付单（SELECT ... FOR UPDATE），串行化同一支付单的并发回调 */
    default Payment selectByIdForUpdate(String id) {
        return selectOne(new LambdaQueryWrapper<Payment>().eq(Payment::getId, id).last("FOR UPDATE"));
    }
}
