package com.qinghe.paycloud.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qinghe.paycloud.entity.Shift;

public interface ShiftMapper extends BaseMapper<Shift> {

    /** 加行锁读取班次（SELECT ... FOR UPDATE），交班快照与收款回调互斥 */
    default Shift selectByIdForUpdate(String id) {
        return selectOne(new LambdaQueryWrapper<Shift>().eq(Shift::getId, id).last("FOR UPDATE"));
    }
}
