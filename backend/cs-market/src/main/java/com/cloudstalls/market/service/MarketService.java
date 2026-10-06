package com.cloudstalls.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.MarketSaveRequest;
import com.cloudstalls.market.dto.MarketVO;
import com.cloudstalls.market.entity.Market;
import com.cloudstalls.market.entity.StallAttendance;
import com.cloudstalls.market.mapper.MarketMapper;
import com.cloudstalls.market.mapper.StallAttendanceMapper;
import com.cloudstalls.market.mapper.StallMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

/**
 * 市集管理
 */
@Service
@RequiredArgsConstructor
public class MarketService {

    private final MarketMapper marketMapper;
    private final StallMapper stallMapper;
    private final StallAttendanceMapper attendanceMapper;

    public PageResult<MarketVO> page(PageQuery query, String keyword, Integer status) {
        Page<Market> page = marketMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Market>lambdaQuery()
                        .like(StringUtils.hasText(keyword), Market::getName, keyword)
                        .eq(status != null, Market::getStatus, status)
                        .orderByDesc(Market::getCreateTime));
        List<MarketVO> list = page.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public MarketVO detail(Long id) {
        return toVO(requireMarket(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(MarketSaveRequest request) {
        Market market = new Market();
        apply(market, request);
        market.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        marketMapper.insert(market);
        return market.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, MarketSaveRequest request) {
        Market market = requireMarket(id);
        apply(market, request);
        if (request.getStatus() != null) {
            market.setStatus(request.getStatus());
        }
        marketMapper.updateById(market);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireMarket(id);
        Long stallCount = stallMapper.selectCount(Wrappers.<com.cloudstalls.market.entity.Stall>lambdaQuery()
                .eq(com.cloudstalls.market.entity.Stall::getMarketId, id)
                .ne(com.cloudstalls.market.entity.Stall::getStatus, 3));
        if (stallCount != null && stallCount > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "市集下仍有营业/停业中的摊位，不能删除");
        }
        marketMapper.deleteById(id);
    }

    public Market requireMarket(Long id) {
        Market market = marketMapper.selectById(id);
        if (market == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "市集不存在");
        }
        return market;
    }

    private void apply(Market market, MarketSaveRequest request) {
        if (StringUtils.hasText(request.getName())) {
            market.setName(request.getName());
        }
        market.setAddress(request.getAddress());
        market.setOpenTime(request.getOpenTime());
        market.setCloseTime(request.getCloseTime());
        market.setCover(request.getCover());
        market.setIntro(request.getIntro());
    }

    private MarketVO toVO(Market market) {
        MarketVO vo = new MarketVO();
        vo.setId(market.getId());
        vo.setName(market.getName());
        vo.setAddress(market.getAddress());
        vo.setOpenTime(market.getOpenTime());
        vo.setCloseTime(market.getCloseTime());
        vo.setCover(market.getCover());
        vo.setIntro(market.getIntro());
        vo.setStatus(market.getStatus());
        vo.setStallCount(stallMapper.selectCount(Wrappers.<com.cloudstalls.market.entity.Stall>lambdaQuery()
                .eq(com.cloudstalls.market.entity.Stall::getMarketId, market.getId())));
        vo.setOpenStallCount(attendanceMapper.selectCount(Wrappers.<StallAttendance>lambdaQuery()
                .eq(StallAttendance::getMarketId, market.getId())
                .eq(StallAttendance::getWorkDate, LocalDate.now())
                .eq(StallAttendance::getStatus, 1)));
        return vo;
    }
}