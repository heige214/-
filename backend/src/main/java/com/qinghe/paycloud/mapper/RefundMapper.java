package com.qinghe.paycloud.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qinghe.paycloud.entity.Refund;
import org.apache.ibatis.annotations.Mapper;

/** Refund 数据访问（交易中心模块新增）。 */
@Mapper
public interface RefundMapper extends BaseMapper<Refund> {
}
