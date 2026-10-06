package com.cloudstalls.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.market.entity.Market;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MarketMapper extends BaseMapper<Market> {
}