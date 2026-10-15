package com.cloudstalls.product.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "cs.search")
public class SearchProperties {

    private boolean enabled = true;
    private String hosts = "http://127.0.0.1:9200";
    private String index = "cloud_stalls_product";
    private boolean reindexOnStart = true;
}