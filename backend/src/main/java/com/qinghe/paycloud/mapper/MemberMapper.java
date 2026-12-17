package com.qinghe.paycloud.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qinghe.paycloud.entity.Member;

public interface MemberMapper extends BaseMapper<Member> {

    /** 加行锁读取会员（SELECT ... FOR UPDATE），余额读改写必须在事务内经此读取 */
    default Member selectByIdForUpdate(String id) {
        return selectOne(new LambdaQueryWrapper<Member>().eq(Member::getId, id).last("FOR UPDATE"));
    }
}
