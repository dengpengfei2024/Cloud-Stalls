package com.cloudstalls.market.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.market.entity.Stall;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface StallMapper extends BaseMapper<Stall> {

    /**
     * 信用分变更：数据库侧做上下限约束，避免并发把分数打到 0 以下/120 以上
     */
    @Update("UPDATE t_stall SET credit_score = LEAST(120, GREATEST(0, credit_score + #{delta})), "
            + "update_time = NOW() WHERE id = #{stallId}")
    int adjustCredit(@Param("stallId") Long stallId, @Param("delta") int delta);

    /**
     * 布隆过滤器预热需要跨租户读取全部摊位 ID
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT id FROM t_stall WHERE deleted = 0")
    List<Long> selectAllIds();
}