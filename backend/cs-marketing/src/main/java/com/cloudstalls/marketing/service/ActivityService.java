package com.cloudstalls.marketing.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.marketing.dto.ActivitySaveRequest;
import com.cloudstalls.marketing.entity.Activity;
import com.cloudstalls.marketing.mapper.ActivityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityMapper activityMapper;
    private final StallClient stallClient;

    public Long create(Long userId, ActivitySaveRequest request) {
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        if (request.getStartTime().isAfter(request.getEndTime())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "开始时间必须早于结束时间");
        }
        Activity activity = new Activity();
        activity.setStallId(stall.getId());
        activity.setMarketId(request.getMarketId() == null ? stall.getMarketId() : request.getMarketId());
        activity.setTitle(request.getTitle());
        activity.setContent(request.getContent());
        activity.setStartTime(request.getStartTime());
        activity.setEndTime(request.getEndTime());
        activity.setStatus(1);
        activityMapper.insert(activity);
        return activity.getId();
    }

    public List<Activity> merchantList(Long userId) {
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        return activityMapper.selectList(Wrappers.<Activity>lambdaQuery()
                .eq(Activity::getStallId, stall.getId())
                .orderByDesc(Activity::getId));
    }

    public List<Activity> userList(Long marketId) {
        LocalDateTime now = LocalDateTime.now();
        return activityMapper.selectList(Wrappers.<Activity>lambdaQuery()
                .eq(Activity::getStatus, 1)
                .eq(marketId != null, Activity::getMarketId, marketId)
                .le(Activity::getStartTime, now)
                .ge(Activity::getEndTime, now)
                .orderByAsc(Activity::getEndTime));
    }
}