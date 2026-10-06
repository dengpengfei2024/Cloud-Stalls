package com.cloudstalls.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.ZoneSaveRequest;
import com.cloudstalls.market.entity.Zone;
import com.cloudstalls.market.mapper.MarketMapper;
import com.cloudstalls.market.mapper.ZoneMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ZoneService {

    private final ZoneMapper zoneMapper;
    private final MarketMapper marketMapper;

    public List<Zone> listByMarket(Long marketId) {
        return zoneMapper.selectList(Wrappers.<Zone>lambdaQuery()
                .eq(Zone::getMarketId, marketId)
                .orderByAsc(Zone::getSort)
                .orderByAsc(Zone::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(Long marketId, ZoneSaveRequest request) {
        if (marketMapper.selectById(marketId) == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "市集不存在");
        }
        Zone zone = new Zone();
        zone.setMarketId(marketId);
        zone.setName(request.getName());
        zone.setSort(request.getSort() == null ? 0 : request.getSort());
        zoneMapper.insert(zone);
        return zone.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ZoneSaveRequest request) {
        Zone zone = require(id);
        zone.setName(request.getName());
        zone.setSort(request.getSort() == null ? 0 : request.getSort());
        zoneMapper.updateById(zone);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        zoneMapper.deleteById(id);
    }

    public Zone require(Long id) {
        Zone zone = zoneMapper.selectById(id);
        if (zone == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "区域不存在");
        }
        return zone;
    }
}