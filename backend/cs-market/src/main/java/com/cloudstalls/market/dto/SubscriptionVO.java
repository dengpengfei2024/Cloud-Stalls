package com.cloudstalls.market.dto;

import com.cloudstalls.market.entity.StallSubscription;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class SubscriptionVO {

    private Long stallId;
    private String stallName;
    private Integer subscriptionType;
    private LocalDateTime subscriptionExpire;
    private boolean active;
    private List<StallSubscription> records = new ArrayList<>();
}