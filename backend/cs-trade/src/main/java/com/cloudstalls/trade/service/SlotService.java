package com.cloudstalls.trade.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.trade.dto.SlotSaveRequest;
import com.cloudstalls.trade.dto.SlotUpdateRequest;
import com.cloudstalls.trade.dto.SlotVO;
import com.cloudstalls.trade.entity.StallSlot;
import com.cloudstalls.trade.mapper.StallSlotMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * 时段产能配置：摊主按日期 + 时段放量
 */
@Service
@RequiredArgsConstructor
public class SlotService {

    private final StallSlotMapper slotMapper;
    private final StockService stockService;
    private final StallClient stallClient;

    public List<SlotVO> merchantSlots(Long userId, LocalDate date) {
        StallDTO stall = currentStall(userId);
        LocalDate start = date == null ? LocalDate.now() : date;
        List<StallSlot> slots = slotMapper.selectList(Wrappers.<StallSlot>lambdaQuery()
                .eq(StallSlot::getStallId, stall.getId())
                .ge(StallSlot::getSlotDate, start)
                .orderByAsc(StallSlot::getSlotDate)
                .orderByAsc(StallSlot::getStartTime));
        return slots.stream().map(this::toVO).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, SlotSaveRequest request) {
        StallDTO stall = currentStall(userId);
        validate(request.getSlotDate(), request.getStartTime(), request.getEndTime());
        StallSlot slot = new StallSlot();
        slot.setStallId(stall.getId());
        slot.setSlotDate(request.getSlotDate());
        slot.setStartTime(request.getStartTime());
        slot.setEndTime(request.getEndTime());
        slot.setCapacity(request.getCapacity());
        slot.setSold(0);
        slot.setStatus(1);
        try {
            slotMapper.insert(slot);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.REPEAT_SUBMIT, "该日期时段已存在");
        }
        stockService.initIfAbsent(slot);
        return slot.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long slotId, SlotUpdateRequest request) {
        StallDTO stall = currentStall(userId);
        StallSlot slot = require(slotId);
        if (!stall.getId().equals(slot.getStallId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权操作其他摊位的时段");
        }
        if (request.getCapacity() != null) {
            int sold = slot.getSold() == null ? 0 : slot.getSold();
            if (request.getCapacity() < sold) {
                throw new BizException(ErrorCode.PARAM_ERROR, "产能不能小于已售数量");
            }
            stockService.adjustCapacity(slotId, request.getCapacity() - slot.getCapacity());
            slot.setCapacity(request.getCapacity());
        }
        if (request.getStatus() != null) {
            slot.setStatus(request.getStatus());
        }
        slotMapper.updateById(slot);
    }

    public List<SlotVO> userSlots(Long stallId, LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        List<StallSlot> slots = slotMapper.selectList(Wrappers.<StallSlot>lambdaQuery()
                .eq(StallSlot::getStallId, stallId)
                .eq(StallSlot::getSlotDate, day)
                .eq(StallSlot::getStatus, 1)
                .orderByAsc(StallSlot::getStartTime));
        return slots.stream().map(this::toVO).toList();
    }

    public StallSlot require(Long slotId) {
        StallSlot slot = slotMapper.selectById(slotId);
        if (slot == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "时段不存在");
        }
        return slot;
    }

    public StallDTO currentStall(Long userId) {
        return FeignResults.require(stallClient.getStallByOwner(userId));
    }

    public List<StallSlot> listTodayAndFuture() {
        return slotMapper.selectList(Wrappers.<StallSlot>lambdaQuery()
                .ge(StallSlot::getSlotDate, LocalDate.now())
                .eq(StallSlot::getStatus, 1));
    }

    public SlotVO toVO(StallSlot slot) {
        SlotVO vo = new SlotVO();
        vo.setId(slot.getId());
        vo.setStallId(slot.getStallId());
        vo.setSlotDate(slot.getSlotDate());
        vo.setStartTime(slot.getStartTime());
        vo.setEndTime(slot.getEndTime());
        vo.setCapacity(slot.getCapacity());
        vo.setSold(slot.getSold());
        vo.setRemain(stockService.remain(slot));
        vo.setStatus(slot.getStatus());
        return vo;
    }

    private void validate(LocalDate date, LocalTime start, LocalTime end) {
        if (date.isBefore(LocalDate.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不能配置过去的日期");
        }
        if (!start.isBefore(end)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "开始时间必须早于结束时间");
        }
        if (date.equals(LocalDate.now()) && end.isBefore(LocalTime.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该时段已结束");
        }
    }
}