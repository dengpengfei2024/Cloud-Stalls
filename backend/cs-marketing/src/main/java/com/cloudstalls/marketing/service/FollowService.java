package com.cloudstalls.marketing.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.marketing.entity.Follow;
import com.cloudstalls.marketing.mapper.FollowMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 关注摊主：出摊时可做推送（本期先提供关注关系与列表）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowMapper followMapper;
    private final StallClient stallClient;

    public void follow(Long userId, Long stallId) {
        followMapper.insertIgnore(userId, stallId);
    }

    public void unfollow(Long userId, Long stallId) {
        followMapper.deleteFollow(userId, stallId);
    }

    public List<Map<String, Object>> list(Long userId) {
        List<Follow> follows = followMapper.selectList(Wrappers.<Follow>lambdaQuery()
                .eq(Follow::getUserId, userId)
                .orderByDesc(Follow::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Follow follow : follows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("stallId", follow.getStallId());
            try {
                StallDTO stall = FeignResults.require(stallClient.getStall(follow.getStallId()));
                item.put("stallName", stall.getName());
                item.put("cover", stall.getCover());
                item.put("openToday", FeignResults.require(
                        stallClient.isOpenToday(follow.getStallId(), LocalDate.now().toString())));
            } catch (Exception e) {
                log.debug("查询关注摊位信息失败 stallId={}", follow.getStallId());
            }
            result.add(item);
        }
        return result;
    }
}