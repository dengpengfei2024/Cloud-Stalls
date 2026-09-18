package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.RankItemDTO;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MarketingClientFallback implements FallbackFactory<MarketingClient> {

    @Override
    public MarketingClient create(Throwable cause) {
        return (date, limit) -> Result.ok(List.of());
    }
}