package com.qinghe.paycloud.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qinghe.paycloud.entity.StoreOrder;

public interface StoreOrderMapper extends BaseMapper<StoreOrder> {

    /** 加行锁读取订单（SELECT ... FOR UPDATE），串行化同一订单的并发状态变更 */
    default StoreOrder selectByIdForUpdate(String id) {
        return selectOne(new LambdaQueryWrapper<StoreOrder>().eq(StoreOrder::getId, id).last("FOR UPDATE"));
    }
}
