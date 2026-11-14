package com.cloudstalls.ops.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.ops.entity.OpsSlowSql;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OpsSlowSqlMapper extends BaseMapper<OpsSlowSql> {
}