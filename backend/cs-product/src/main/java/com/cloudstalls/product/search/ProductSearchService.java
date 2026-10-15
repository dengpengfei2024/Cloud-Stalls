package com.cloudstalls.product.search;

import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.product.config.SearchProperties;
import com.cloudstalls.product.dto.ProductVO;
import com.cloudstalls.product.entity.Product;
import com.cloudstalls.product.mapper.ProductMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.util.EntityUtils;
import org.elasticsearch.client.Request;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.ResponseException;
import org.elasticsearch.client.RestClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * ES 7.12 商品搜索：
 * - 索引以 keyword 做精确/通配，text 做分词匹配；
 * - 商品增删改后增量同步；
 * - 查询失败时由 ProductService 回退 MySQL LIKE。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSearchService {

    private final RestClient restClient;
    private final SearchProperties properties;
    private final ObjectMapper objectMapper;
    private final ProductMapper productMapper;
    private final StallClient stallClient;

    public boolean enabled() {
        return properties.isEnabled();
    }

    public void ensureIndex() {
        String index = properties.getIndex();
        try {
            Request head = new Request("HEAD", "/" + index);
            restClient.performRequest(head);
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() == 404) {
                createIndex();
            } else {
                log.warn("检查 ES 索引失败: {}", e.getMessage());
            }
        } catch (Exception e) {
            log.warn("ES 不可用，跳过索引初始化: {}", e.getMessage());
        }
    }

    private void createIndex() {
        String mapping = """
                {
                  "settings": {"number_of_shards": 1, "number_of_replicas": 0},
                  "mappings": {
                    "properties": {
                      "id": {"type": "long"},
                      "stallId": {"type": "long"},
                      "marketId": {"type": "long"},
                      "stallName": {"type": "keyword"},
                      "categoryId": {"type": "long"},
                      "name": {"type": "text", "analyzer": "standard",
                                "fields": {"keyword": {"type": "keyword", "ignore_above": 128}}},
                      "intro": {"type": "text", "analyzer": "standard"},
                      "cover": {"type": "keyword", "index": false},
                      "price": {"type": "double"},
                      "originPrice": {"type": "double"},
                      "unit": {"type": "keyword"},
                      "dailyLimit": {"type": "integer"},
                      "status": {"type": "integer"},
                      "sort": {"type": "integer"}
                    }
                  }
                }
                """;
        try {
            Request request = new Request("PUT", "/" + properties.getIndex());
            request.setJsonEntity(mapping);
            restClient.performRequest(request);
            log.info("ES 索引已创建: {}", properties.getIndex());
        } catch (Exception e) {
            log.warn("创建 ES 索引失败: {}", e.getMessage());
        }
    }

    public void index(Product product) {
        if (!properties.isEnabled() || product == null || product.getId() == null) {
            return;
        }
        try {
            ensureIndex();
            ProductVO vo = toVO(product);
            String body = objectMapper.writeValueAsString(vo);
            Request request = new Request("PUT",
                    "/" + properties.getIndex() + "/_doc/" + product.getId());
            request.setJsonEntity(body);
            restClient.performRequest(request);
        } catch (Exception e) {
            log.warn("同步商品到 ES 失败 productId={}: {}", product.getId(), e.getMessage());
        }
    }

    public void delete(Long productId) {
        if (!properties.isEnabled() || productId == null) {
            return;
        }
        try {
            Request request = new Request("DELETE",
                    "/" + properties.getIndex() + "/_doc/" + productId);
            restClient.performRequest(request);
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() != 404) {
                log.warn("删除 ES 商品文档失败 productId={}: {}", productId, e.getMessage());
            }
        } catch (Exception e) {
            log.warn("删除 ES 商品文档失败 productId={}: {}", productId, e.getMessage());
        }
    }

    public PageResult<ProductVO> search(String keyword, Long stallId, long page, long size) {
        ensureIndex();
        ObjectNode root = objectMapper.createObjectNode();
        root.put("from", Math.max(0, (page - 1) * size));
        root.put("size", Math.min(Math.max(size, 1), 100));
        root.put("track_total_hits", true);

        ObjectNode bool = objectMapper.createObjectNode();
        ArrayNode filter = objectMapper.createArrayNode();
        ObjectNode status = objectMapper.createObjectNode();
        status.set("term", objectMapper.createObjectNode().put("status", 1));
        filter.add(status);
        if (stallId != null) {
            ObjectNode stall = objectMapper.createObjectNode();
            stall.set("term", objectMapper.createObjectNode().put("stallId", stallId));
            filter.add(stall);
        }
        bool.set("filter", filter);

        if (StringUtils.hasText(keyword)) {
            ArrayNode should = objectMapper.createArrayNode();
            String kw = keyword.trim();
            should.add(matchClause("name", kw, 6, "phrase"));
            should.add(matchClause("name", kw, 3, "and"));
            should.add(matchClause("intro", kw, 1, "and"));
            ObjectNode wildcard = objectMapper.createObjectNode();
            wildcard.set("wildcard", objectMapper.createObjectNode()
                    .set("name.keyword", objectMapper.createObjectNode()
                            .put("value", "*" + escapeWildcard(kw) + "*").put("boost", 2)));
            should.add(wildcard);
            bool.set("should", should);
            bool.put("minimum_should_match", 1);
        } else {
            bool.set("must", objectMapper.createArrayNode()
                    .add(objectMapper.createObjectNode().set("match_all",
                            objectMapper.createObjectNode())));
        }
        root.set("query", objectMapper.createObjectNode().set("bool", bool));

        ArrayNode sort = objectMapper.createArrayNode();
        sort.add(objectMapper.createObjectNode().put("_score", "desc"));
        sort.add(objectMapper.createObjectNode().put("id", "desc"));
        root.set("sort", sort);

        try {
            Request request = new Request("POST", "/" + properties.getIndex() + "/_search");
            request.setJsonEntity(objectMapper.writeValueAsString(root));
            Response response = restClient.performRequest(request);
            JsonNode result = objectMapper.readTree(EntityUtils.toString(response.getEntity()));
            long total = result.path("hits").path("total").path("value").asLong(0);
            List<ProductVO> list = new ArrayList<>();
            for (JsonNode hit : result.path("hits").path("hits")) {
                JsonNode source = hit.path("_source");
                list.add(objectMapper.treeToValue(source, ProductVO.class));
            }
            return PageResult.of(list, total, page, size);
        } catch (Exception e) {
            log.warn("ES 搜索失败，回退 MySQL: {}", e.getMessage());
            throw new IllegalStateException("ES search failed", e);
        }
    }

    private ObjectNode matchClause(String field, String keyword, double boost, String operator) {
        ObjectNode clause = objectMapper.createObjectNode();
        ObjectNode match = objectMapper.createObjectNode();
        ObjectNode fieldNode = objectMapper.createObjectNode();
        fieldNode.put("query", keyword);
        if ("and".equals(operator)) {
            fieldNode.put("operator", "and");
        }
        fieldNode.put("boost", boost);
        match.set(field, fieldNode);
        clause.set("match", match);
        return clause;
    }

    private String escapeWildcard(String value) {
        return value.replace("\\", "\\\\")
                .replace("*", "\\*")
                .replace("?", "\\?");
    }

    public void reindexAll() {
        if (!properties.isEnabled()) {
            return;
        }
        ensureIndex();
        List<Product> products = productMapper.selectList(null);
        for (Product product : products) {
            index(product);
        }
        log.info("ES 商品全量重建完成，共 {} 条", products.size());
    }

    public long count() {
        try {
            ensureIndex();
            Request request = new Request("GET", "/" + properties.getIndex() + "/_count");
            Response response = restClient.performRequest(request);
            JsonNode node = objectMapper.readTree(EntityUtils.toString(response.getEntity()));
            return node.path("count").asLong(0);
        } catch (Exception e) {
            return -1;
        }
    }

    private ProductVO toVO(Product product) {
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setStallId(product.getStallId());
        vo.setCategoryId(product.getCategoryId());
        vo.setName(product.getName());
        vo.setCover(product.getCover());
        vo.setPrice(product.getPrice() == null ? BigDecimal.ZERO : product.getPrice());
        vo.setOriginPrice(product.getOriginPrice());
        vo.setUnit(product.getUnit());
        vo.setIntro(product.getIntro());
        vo.setDailyLimit(product.getDailyLimit());
        vo.setSort(product.getSort());
        vo.setStatus(product.getStatus());
        try {
            StallDTO stall = FeignResults.require(stallClient.getStall(product.getStallId()));
            if (stall != null) {
                vo.setStallName(stall.getName());
                vo.setMarketId(stall.getMarketId());
            }
        } catch (Exception e) {
            log.debug("索引商品时查询摊位失败 stallId={}", product.getStallId());
        }
        return vo;
    }
}