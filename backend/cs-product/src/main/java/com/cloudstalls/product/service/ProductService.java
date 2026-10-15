package com.cloudstalls.product.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.product.dto.ProductSaveRequest;
import com.cloudstalls.product.dto.ProductVO;
import com.cloudstalls.product.entity.Product;
import com.cloudstalls.product.mapper.ProductMapper;
import com.cloudstalls.product.search.ProductSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商品管理：摊主只能操作自己摊位下的商品
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final StallClient stallClient;
    private final ProductSearchService productSearchService;

    public PageResult<ProductVO> merchantPage(Long userId, PageQuery query, Integer status, String keyword) {
        Long stallId = currentStall(userId).getId();
        Page<Product> page = productMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Product>lambdaQuery()
                        .eq(Product::getStallId, stallId)
                        .eq(status != null, Product::getStatus, status)
                        .like(StringUtils.hasText(keyword), Product::getName, keyword)
                        .orderByAsc(Product::getSort)
                        .orderByDesc(Product::getId));
        return PageResult.of(page.getRecords().stream().map(this::toVO).toList(),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, ProductSaveRequest request) {
        Long stallId = currentStall(userId).getId();
        Product product = new Product();
        product.setStallId(stallId);
        apply(product, request);
        if (product.getStatus() == null) {
            product.setStatus(1);
        }
        productMapper.insert(product);
        productSearchService.index(product);
        return product.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long id, ProductSaveRequest request) {
        Product product = requireOwned(userId, id);
        apply(product, request);
        productMapper.updateById(product);
        productSearchService.index(product);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        requireOwned(userId, id);
        productMapper.deleteById(id);
        productSearchService.delete(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long userId, Long id, Integer status) {
        Product product = requireOwned(userId, id);
        product.setStatus(status);
        productMapper.updateById(product);
        productSearchService.index(product);
    }

    public List<ProductVO> listByStall(Long stallId) {
        List<Product> products = productMapper.selectList(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStallId, stallId)
                .eq(Product::getStatus, 1)
                .orderByAsc(Product::getSort)
                .orderByDesc(Product::getId));
        List<ProductVO> list = products.stream().map(this::toVO).toList();
        try {
            StallDTO stall = FeignResults.require(stallClient.getStall(stallId));
            if (stall != null) {
                list.forEach(vo -> {
                    vo.setStallName(stall.getName());
                    vo.setMarketId(stall.getMarketId());
                });
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    /**
     * 开发期用 MySQL LIKE 兜底；生产切 ES 时只替换本方法实现，接口契约不变。
     */
    public PageResult<ProductVO> search(PageQuery query, String keyword, Long stallId) {
        if (productSearchService.enabled() && StringUtils.hasText(keyword)) {
            try {
                return productSearchService.search(keyword, stallId, query.getPage(), query.getSize());
            } catch (Exception e) {
                // ES 故障时自动回退 MySQL LIKE，保证搜索可用
            }
        }
        Page<Product> page = productMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Product>lambdaQuery()
                        .eq(Product::getStatus, 1)
                        .eq(stallId != null, Product::getStallId, stallId)
                        .and(StringUtils.hasText(keyword), w -> w
                                .like(Product::getName, keyword)
                                .or().like(Product::getIntro, keyword))
                        .orderByDesc(Product::getId));
        return PageResult.of(page.getRecords().stream().map(this::toVO).toList(),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    public ProductVO detail(Long id) {
        ProductVO vo = toVO(require(id));
        try {
            StallDTO stall = FeignResults.require(stallClient.getStall(vo.getStallId()));
            if (stall != null) {
                vo.setStallName(stall.getName());
                vo.setMarketId(stall.getMarketId());
            }
        } catch (Exception ignored) {
        }
        return vo;
    }

    public void reindexAll() {
        productSearchService.reindexAll();
    }

    public long searchIndexCount() {
        return productSearchService.count();
    }

    public Product require(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "商品不存在");
        }
        return product;
    }

    public List<Product> batch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Product> products = productMapper.selectBatchIds(ids);
        Map<Long, Product> map = products.stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        return ids.stream().map(map::get).filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparing(Product::getId)).toList();
    }

    private Product requireOwned(Long userId, Long id) {
        Long stallId = currentStall(userId).getId();
        Product product = require(id);
        if (!stallId.equals(product.getStallId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权操作其他摊位的商品");
        }
        return product;
    }

    private StallDTO currentStall(Long userId) {
        return FeignResults.require(stallClient.getStallByOwner(userId));
    }

    private void apply(Product product, ProductSaveRequest request) {
        product.setCategoryId(request.getCategoryId());
        product.setName(request.getName());
        product.setCover(request.getCover());
        product.setImages(request.getImages() == null ? null : JSONUtil.toJsonStr(request.getImages()));
        product.setPrice(request.getPrice());
        product.setOriginPrice(request.getOriginPrice());
        product.setUnit(request.getUnit());
        product.setIntro(request.getIntro());
        product.setDailyLimit(request.getDailyLimit() == null ? 0 : request.getDailyLimit());
        product.setSort(request.getSort() == null ? 0 : request.getSort());
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }
    }

    private ProductVO toVO(Product product) {
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setStallId(product.getStallId());
        vo.setCategoryId(product.getCategoryId());
        vo.setName(product.getName());
        vo.setCover(product.getCover());
        vo.setPrice(product.getPrice());
        vo.setOriginPrice(product.getOriginPrice());
        vo.setUnit(product.getUnit());
        vo.setIntro(product.getIntro());
        vo.setDailyLimit(product.getDailyLimit());
        vo.setSort(product.getSort());
        vo.setStatus(product.getStatus());
        if (StringUtils.hasText(product.getImages())) {
            try {
                vo.setImages(JSONUtil.toList(product.getImages(), String.class));
            } catch (Exception e) {
                vo.setImages(new ArrayList<>());
            }
        } else {
            vo.setImages(new ArrayList<>());
        }
        return vo;
    }
}