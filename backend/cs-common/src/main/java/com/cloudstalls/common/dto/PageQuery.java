package com.cloudstalls.common.dto;

import lombok.Data;

/**
 * 分页入参：page 从 1 开始，size 最大 100
 */
@Data
public class PageQuery {

    private long page = 1;
    private long size = 20;

    public long getPage() {
        return Math.max(1, page);
    }

    public long getSize() {
        if (size <= 0) {
            return 20;
        }
        return Math.min(size, 100);
    }
}