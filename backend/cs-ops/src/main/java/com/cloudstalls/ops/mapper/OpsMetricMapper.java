package com.cloudstalls.ops.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.ops.entity.OpsMetric;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OpsMetricMapper extends BaseMapper<OpsMetric> {
}