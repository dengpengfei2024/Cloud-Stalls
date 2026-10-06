package com.cloudstalls.market.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.common.util.RedisKeys;
import com.cloudstalls.market.dto.MerchantStallUpdateRequest;
import com.cloudstalls.market.dto.StallSaveRequest;
import com.cloudstalls.market.dto.StallVO;
import com.cloudstalls.market.dto.TraceVO;
import com.cloudstalls.market.entity.Market;
import com.cloudstalls.market.entity.Stall;
import com.cloudstalls.market.entity.StallAttendance;
import com.cloudstalls.market.entity.StallCertificate;
import com.cloudstalls.market.entity.Zone;
import com.cloudstalls.market.mapper.MarketMapper;
import com.cloudstalls.market.mapper.StallAttendanceMapper;
import com.cloudstalls.market.mapper.StallCertificateMapper;
import com.cloudstalls.market.mapper.StallMapper;
import com.cloudstalls.market.mapper.ZoneMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * 摊位服务（含缓存三件套 + 多级缓存）
 * <p>
 * 读：Caffeine(5min) -> Redis(30min + 随机抖动) -> Redisson 互斥重建 -> DB
 * 防穿透：布隆过滤器 + 空值缓存 2min
 * 写：更新 DB 后删除缓存，并延迟二次删除（延迟双删）
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StallService {

    private static final Duration DETAIL_TTL = Duration.ofMinutes(30);
    private static final Duration NULL_TTL = Duration.ofMinutes(2);

    private final StallMapper stallMapper;
    private final MarketMapper marketMapper;
    private final ZoneMapper zoneMapper;
    private final StallAttendanceMapper attendanceMapper;
    private final StallCertificateMapper certificateMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final RedissonClient redissonClient;
    private final RBloomFilter<Long> stallBloomFilter;

    private final Cache<Long, StallVO> localCache = Caffeine.newBuilder()
            .maximumSize(2000)
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();

    /* ==================== 管理端 ==================== */

    public PageResult<StallVO> adminPage(PageQuery query, Long marketId, Integer status,
                                         String category, String keyword) {
        Page<Stall> page = stallMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Stall>lambdaQuery()
                        .eq(marketId != null, Stall::getMarketId, marketId)
                        .eq(status != null, Stall::getStatus, status)
                        .eq(StringUtils.hasText(category), Stall::getCategory, category)
                        .like(StringUtils.hasText(keyword), Stall::getName, keyword)
                        .orderByDesc(Stall::getCreateTime));
        List<StallVO> list = page.getRecords().stream().map(s -> buildVO(s, false)).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(StallSaveRequest request) {
        Market market = marketMapper.selectById(request.getMarketId());
        if (market == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "市集不存在");
        }
        if (request.getZoneId() != null) {
            Zone zone = zoneMapper.selectById(request.getZoneId());
            if (zone == null || !zone.getMarketId().equals(request.getMarketId())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "区域不属于该市集");
            }
        }
        Stall stall = new Stall();
        stall.setMarketId(request.getMarketId());
        stall.setZoneId(request.getZoneId());
        stall.setOwnerUserId(request.getOwnerUserId());
        stall.setCode(StringUtils.hasText(request.getCode()) ? request.getCode() : generateCode(request.getMarketId()));
        stall.setName(request.getName());
        stall.setCategory(request.getCategory());
        stall.setCover(request.getCover());
        stall.setImages(request.getImages() == null ? null : JSONUtil.toJsonStr(request.getImages()));
        stall.setIntro(request.getIntro());
        stall.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        stall.setCreditScore(100);
        stall.setSubscriptionType(request.getSubscriptionType() == null ? 1 : request.getSubscriptionType());
        ensureCodeUnique(request.getMarketId(), stall.getCode());
        stallMapper.insert(stall);
        stallBloomFilter.add(stall.getId());
        return stall.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, StallSaveRequest request) {
        Stall stall = require(id);
        if (request.getZoneId() != null) {
            stall.setZoneId(request.getZoneId());
        }
        if (request.getOwnerUserId() != null) {
            stall.setOwnerUserId(request.getOwnerUserId());
        }
        if (StringUtils.hasText(request.getCode()) && !request.getCode().equals(stall.getCode())) {
            ensureCodeUnique(stall.getMarketId(), request.getCode());
            stall.setCode(request.getCode());
        }
        if (StringUtils.hasText(request.getName())) {
            stall.setName(request.getName());
        }
        if (request.getCategory() != null) {
            stall.setCategory(request.getCategory());
        }
        if (request.getCover() != null) {
            stall.setCover(request.getCover());
        }
        if (request.getImages() != null) {
            stall.setImages(JSONUtil.toJsonStr(request.getImages()));
        }
        if (request.getIntro() != null) {
            stall.setIntro(request.getIntro());
        }
        if (request.getStatus() != null) {
            stall.setStatus(request.getStatus());
        }
        if (request.getSubscriptionType() != null) {
            stall.setSubscriptionType(request.getSubscriptionType());
        }
        stallMapper.updateById(stall);
        evict(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer status) {
        Stall stall = require(id);
        stall.setStatus(status);
        stallMapper.updateById(stall);
        evict(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateSubscription(Stall stall) {
        stallMapper.updateById(stall);
        evict(stall.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateByMerchant(Long userId, MerchantStallUpdateRequest request) {
        Stall stall = requireByOwner(userId);
        if (StringUtils.hasText(request.getName())) {
            stall.setName(request.getName());
        }
        if (request.getCategory() != null) {
            stall.setCategory(request.getCategory());
        }
        if (request.getCover() != null) {
            stall.setCover(request.getCover());
        }
        if (request.getImages() != null) {
            stall.setImages(JSONUtil.toJsonStr(request.getImages()));
        }
        if (request.getIntro() != null) {
            stall.setIntro(request.getIntro());
        }
        stallMapper.updateById(stall);
        evict(stall.getId());
    }

    /* ==================== 用户端 ==================== */

    public PageResult<StallVO> userPage(PageQuery query, Long marketId, String category,
                                        boolean openOnly, String keyword) {
        Set<Long> openStallIds = openStallIdsToday();
        if (openOnly && openStallIds.isEmpty()) {
            return PageResult.of(List.of(), 0, query.getPage(), query.getSize());
        }
        Page<Stall> page = stallMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Stall>lambdaQuery()
                        .eq(Stall::getStatus, 1)
                        .eq(marketId != null, Stall::getMarketId, marketId)
                        .eq(StringUtils.hasText(category), Stall::getCategory, category)
                        .like(StringUtils.hasText(keyword), Stall::getName, keyword)
                        .in(openOnly, Stall::getId, openStallIds)
                        .orderByDesc(Stall::getCreditScore)
                        .orderByAsc(Stall::getId));
        List<StallVO> list = page.getRecords().stream()
                .map(s -> {
                    StallVO vo = buildVO(s, false);
                    vo.setOpenToday(openStallIds.contains(s.getId()));
                    return vo;
                })
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 摊位详情：多级缓存 + 布隆过滤 + 互斥重建
     */
    public StallVO detail(Long id) {
        StallVO vo = loadFromCache(id);
        if (vo == null) {
            return null;
        }
        vo.setOpenToday(isOpenToday(id));
        vo.setCertificateValid(certificateValid(id));
        return vo;
    }

    public TraceVO trace(Long id) {
        StallVO stall = detail(id);
        if (stall == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "摊位不存在");
        }
        TraceVO vo = new TraceVO();
        vo.setStallId(stall.getId());
        vo.setStallName(stall.getName());
        vo.setStallCode(stall.getCode());
        vo.setMarketName(stall.getMarketName());
        vo.setCreditScore(stall.getCreditScore());
        vo.setCreditLevel(creditLevel(stall.getCreditScore()));
        vo.setOpenToday(stall.getOpenToday());

        List<StallCertificate> certificates = certificateMapper.selectList(
                Wrappers.<StallCertificate>lambdaQuery().eq(StallCertificate::getStallId, id));
        for (StallCertificate cert : certificates) {
            TraceVO.CertItem item = new TraceVO.CertItem();
            item.setCertType(cert.getCertType());
            item.setCertName(certName(cert.getCertType()));
            item.setExpireDate(cert.getExpireDate());
            item.setStatus(cert.getStatus());
            vo.getCertificates().add(item);
        }
        return vo;
    }

    public List<StallVO> topStalls(Long marketId, int limit) {
        List<Stall> stalls = stallMapper.selectList(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getMarketId, marketId)
                .eq(Stall::getStatus, 1)
                .orderByDesc(Stall::getCreditScore)
                .last("LIMIT " + Math.min(Math.max(limit, 1), 50)));
        return stalls.stream().map(s -> buildVO(s, false)).toList();
    }

    /* ==================== 内部接口 ==================== */

    public Stall require(Long id) {
        Stall stall = stallMapper.selectById(id);
        if (stall == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "摊位不存在");
        }
        return stall;
    }

    public Stall requireByOwner(Long userId) {
        Stall stall = stallMapper.selectOne(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getOwnerUserId, userId)
                .orderByAsc(Stall::getId)
                .last("LIMIT 1"));
        if (stall == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "您还没有绑定摊位");
        }
        return stall;
    }

    public StallVO myStall(Long userId) {
        return detail(requireByOwner(userId).getId());
    }

    public Integer adjustCredit(Long id, int delta) {
        require(id);
        stallMapper.adjustCredit(id, delta);
        evict(id);
        return require(id).getCreditScore();
    }

    public boolean isOpenToday(Long stallId) {
        String date = LocalDate.now().toString();
        String key = RedisKeys.stallOpen(stallId, date);
        String cached = stringRedisTemplate.opsForValue().get(key);
        if (cached != null) {
            return "1".equals(cached);
        }
        Long count = attendanceMapper.selectCount(Wrappers.<StallAttendance>lambdaQuery()
                .eq(StallAttendance::getStallId, stallId)
                .eq(StallAttendance::getWorkDate, LocalDate.now())
                .eq(StallAttendance::getStatus, 1));
        boolean open = count != null && count > 0;
        stringRedisTemplate.opsForValue().set(key, open ? "1" : "0", ttlUntilMidnight());
        return open;
    }

    public void recordMarketUv(Long marketId, String visitor) {
        String key = RedisKeys.uvMarket(marketId, LocalDate.now().toString().replace("-", ""));
        stringRedisTemplate.opsForHyperLogLog().add(key, visitor);
        stringRedisTemplate.expire(key, Duration.ofDays(35));
    }

    public void recordStallUv(Long stallId, String visitor) {
        String key = RedisKeys.uvStall(stallId, LocalDate.now().toString().replace("-", ""));
        stringRedisTemplate.opsForHyperLogLog().add(key, visitor);
        stringRedisTemplate.expire(key, Duration.ofDays(35));
    }

    /* ==================== 缓存实现 ==================== */

    private StallVO loadFromCache(Long id) {
        StallVO local = localCache.getIfPresent(id);
        if (local != null) {
            return local;
        }
        String key = RedisKeys.stallDetail(id);
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StringUtils.hasText(json)) {
            try {
                StallVO vo = objectMapper.readValue(json, StallVO.class);
                localCache.put(id, vo);
                return vo;
            } catch (Exception e) {
                log.warn("摊位缓存反序列化失败，删除重建: {}", id, e);
                stringRedisTemplate.delete(key);
            }
        }
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(RedisKeys.stallNull(id)))) {
            return null;
        }
        // 布隆过滤器挡住不存在的 ID，避免穿透打库
        if (!stallBloomFilter.contains(id)) {
            cacheNull(id);
            return null;
        }

        RLock lock = redissonClient.getLock(RedisKeys.stallLock(id));
        boolean locked = false;
        try {
            locked = lock.tryLock(0, 10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        try {
            // 双重检查：拿到锁后可能已被其他线程重建
            json = stringRedisTemplate.opsForValue().get(key);
            if (StringUtils.hasText(json)) {
                StallVO vo = objectMapper.readValue(json, StallVO.class);
                localCache.put(id, vo);
                return vo;
            }
            return rebuild(id, locked);
        } catch (Exception e) {
            log.error("重建摊位缓存失败: {}", id, e);
            return rebuild(id, false);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private StallVO rebuild(Long id, boolean cacheable) {
        Stall stall = stallMapper.selectById(id);
        if (stall == null) {
            cacheNull(id);
            return null;
        }
        StallVO vo = buildVO(stall, false);
        if (!cacheable) {
            return vo;
        }
        try {
            String json = objectMapper.writeValueAsString(vo);
            // TTL 加 0~5 分钟随机抖动，避免同一时间大批缓存同时失效（雪崩）
            Duration ttl = DETAIL_TTL.plusSeconds(ThreadLocalRandom.current().nextInt(300));
            stringRedisTemplate.opsForValue().set(RedisKeys.stallDetail(id), json, ttl);
            localCache.put(id, vo);
        } catch (Exception e) {
            log.warn("写摊位缓存失败: {}", id, e);
        }
        return vo;
    }

    private void cacheNull(Long id) {
        stringRedisTemplate.opsForValue().set(RedisKeys.stallNull(id), "1", NULL_TTL);
        localCache.invalidate(id);
    }

    /**
     * 延迟双删：先删一次，500ms 后再生效一次，覆盖并发读写窗口
     */
    private void evict(Long id) {
        localCache.invalidate(id);
        String key = RedisKeys.stallDetail(id);
        stringRedisTemplate.delete(key);
        CompletableFuture.delayedExecutor(500, TimeUnit.MILLISECONDS)
                .execute(() -> stringRedisTemplate.delete(key));
    }

    /* ==================== 组装 ==================== */

    private StallVO buildVO(Stall stall, boolean withExtras) {
        StallVO vo = new StallVO();
        vo.setId(stall.getId());
        vo.setMarketId(stall.getMarketId());
        vo.setZoneId(stall.getZoneId());
        vo.setOwnerUserId(stall.getOwnerUserId());
        vo.setCode(stall.getCode());
        vo.setName(stall.getName());
        vo.setCategory(stall.getCategory());
        vo.setCover(stall.getCover());
        vo.setImages(parseImages(stall.getImages()));
        vo.setIntro(stall.getIntro());
        vo.setStatus(stall.getStatus());
        vo.setCreditScore(stall.getCreditScore());
        vo.setSubscriptionType(stall.getSubscriptionType());
        vo.setSubscriptionExpire(stall.getSubscriptionExpire());

        Market market = marketMapper.selectById(stall.getMarketId());
        if (market != null) {
            vo.setMarketName(market.getName());
        }
        if (stall.getZoneId() != null) {
            Zone zone = zoneMapper.selectById(stall.getZoneId());
            if (zone != null) {
                vo.setZoneName(zone.getName());
            }
        }
        if (withExtras) {
            vo.setOpenToday(isOpenToday(stall.getId()));
            vo.setCertificateValid(certificateValid(stall.getId()));
        }
        return vo;
    }

    private List<String> parseImages(String images) {
        if (!StringUtils.hasText(images)) {
            return new ArrayList<>();
        }
        try {
            return JSONUtil.toList(images, String.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private boolean certificateValid(Long stallId) {
        List<StallCertificate> certificates = certificateMapper.selectList(
                Wrappers.<StallCertificate>lambdaQuery().eq(StallCertificate::getStallId, stallId));
        if (certificates.isEmpty()) {
            return false;
        }
        LocalDate today = LocalDate.now();
        return certificates.stream().noneMatch(c ->
                (c.getExpireDate() != null && c.getExpireDate().isBefore(today))
                        || (c.getStatus() != null && c.getStatus() == 3));
    }

    private Set<Long> openStallIdsToday() {
        List<StallAttendance> list = attendanceMapper.selectList(Wrappers.<StallAttendance>lambdaQuery()
                .eq(StallAttendance::getWorkDate, LocalDate.now())
                .eq(StallAttendance::getStatus, 1));
        return list.stream().map(StallAttendance::getStallId).collect(java.util.stream.Collectors.toSet());
    }

    private String generateCode(Long marketId) {
        long seq = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery().eq(Stall::getMarketId, marketId)) + 1;
        String code;
        do {
            code = "M" + marketId + "-" + String.format("%03d", seq++);
        } while (stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getMarketId, marketId).eq(Stall::getCode, code)) > 0);
        return code;
    }

    private void ensureCodeUnique(Long marketId, String code) {
        Long count = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getMarketId, marketId)
                .eq(Stall::getCode, code));
        if (count != null && count > 0) {
            throw new BizException(ErrorCode.REPEAT_SUBMIT, "摊位编号在该市集已存在");
        }
    }

    private Duration ttlUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        Duration ttl = Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay());
        return ttl.isNegative() || ttl.isZero() ? Duration.ofSeconds(1) : ttl;
    }

    private String creditLevel(Integer score) {
        int value = score == null ? 100 : score;
        if (value >= 110) {
            return "优秀";
        }
        if (value >= 90) {
            return "良好";
        }
        return "需改进";
    }

    private String certName(String certType) {
        return switch (certType) {
            case "BUSINESS_LICENSE" -> "营业执照";
            case "FOOD_PERMIT" -> "食品经营许可证";
            case "HEALTH_CERT" -> "健康证";
            default -> certType;
        };
    }
}