package com.cloudstalls.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.trade.entity.StallSlot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface StallSlotMapper extends BaseMapper<StallSlot> {

    @Update("UPDATE t_stall_slot SET sold = sold + 1 WHERE id = #{id}")
    int increaseSold(@Param("id") Long id);

    @Update("UPDATE t_stall_slot SET sold = GREATEST(0, sold - 1) WHERE id = #{id}")
    int decreaseSold(@Param("id") Long id);
}