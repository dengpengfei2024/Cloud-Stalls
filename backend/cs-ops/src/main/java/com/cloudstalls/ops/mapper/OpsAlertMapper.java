package com.cloudstalls.ops.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.ops.entity.OpsAlert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OpsAlertMapper extends BaseMapper<OpsAlert> {
}