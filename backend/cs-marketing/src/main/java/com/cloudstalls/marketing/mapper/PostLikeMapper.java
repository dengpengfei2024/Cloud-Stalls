package com.cloudstalls.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.marketing.entity.PostLike;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PostLikeMapper extends BaseMapper<PostLike> {

    /** 唯一键 uk_post_user 保证重复点赞不会产生第二条记录 */
    @Insert("INSERT IGNORE INTO t_post_like(post_id, user_id, create_time) VALUES(#{postId}, #{userId}, NOW())")
    int insertIgnore(@Param("postId") Long postId, @Param("userId") Long userId);

    @Delete("DELETE FROM t_post_like WHERE post_id = #{postId} AND user_id = #{userId}")
    int deleteLike(@Param("postId") Long postId, @Param("userId") Long userId);
}