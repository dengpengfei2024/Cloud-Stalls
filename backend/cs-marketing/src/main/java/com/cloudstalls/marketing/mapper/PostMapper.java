package com.cloudstalls.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.marketing.entity.Post;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PostMapper extends BaseMapper<Post> {
}