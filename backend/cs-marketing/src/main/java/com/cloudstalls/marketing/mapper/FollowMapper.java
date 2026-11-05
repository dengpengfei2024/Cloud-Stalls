package com.cloudstalls.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.marketing.entity.Follow;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FollowMapper extends BaseMapper<Follow> {

    @Insert("INSERT IGNORE INTO t_follow(user_id, stall_id, create_time) VALUES(#{userId}, #{stallId}, NOW())")
    int insertIgnore(@Param("userId") Long userId, @Param("stallId") Long stallId);

    @Delete("DELETE FROM t_follow WHERE user_id = #{userId} AND stall_id = #{stallId}")
    int deleteFollow(@Param("userId") Long userId, @Param("stallId") Long stallId);
}