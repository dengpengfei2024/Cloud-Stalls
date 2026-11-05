package com.cloudstalls.marketing.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.CouponLockRequest;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.common.util.RedisKeys;
import com.cloudstalls.marketing.dto.CouponSaveRequest;
import com.cloudstalls.marketing.dto.CouponVO;
import com.cloudstalls.marketing.dto.UserCouponVO;
import com.cloudstalls.marketing.entity.Coupon;
import com.cloudstalls.marketing.entity.UserCoupon;
import com.cloudstalls.marketing.mapper.CouponMapper;
import com.cloudstalls.marketing.mapper.UserCouponMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 优惠券：领券 Lua 原子扣减，用券三态（未用/锁定/已用）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private static final int RECEIVE_SUCCESS = 1;
    private static final int RECEIVE_EMPTY = 0;
    private static final int RECEIVE_NOT_INIT = -1;
    private static final int RECEIVE_OVER_LIMIT = -2;

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> couponReceiveScript;
    private final StallClient stallClient;

    /* ==================== 用户端 ==================== */

    public List<CouponVO> available(Long userId, Long stallId) {
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> coupons = couponMapper.selectList(Wrappers.<Coupon>lambdaQuery()
                .eq(Coupon::getStatus, 1)
                .le(Coupon::getValidStart, now)
                .ge(Coupon::getValidEnd, now)
                .gt(Coupon::getRemain, 0)
                .and(stallId != null, w -> w.eq(Coupon::getStallId, 0L).or().eq(Coupon::getStallId, stallId))
                .orderByAsc(Coupon::getThresholdAmount));
        if (coupons.isEmpty()) {
            return List.of();
        }
        Set<Long> receivedIds = userCouponMapper.selectList(Wrappers.<UserCoupon>lambdaQuery()
                        .eq(UserCoupon::getUserId, userId)
                        .in(UserCoupon::getCouponId, coupons.stream().map(Coupon::getId).toList()))
                .stream().map(UserCoupon::getCouponId).collect(Collectors.toSet());
        List<CouponVO> result = new ArrayList<>();
        for (Coupon coupon : coupons) {
            CouponVO vo = toVO(coupon);
            vo.setReceived(receivedIds.contains(coupon.getId()));
            result.add(vo);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long receive(Long userId, Long couponId) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || coupon.getStatus() == null || coupon.getStatus() != 1) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "优惠券不存在或已停发");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getValidStart()) || now.isAfter(coupon.getValidEnd())) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "不在领取时间内");
        }
        Long result = stringRedisTemplate.execute(couponReceiveScript,
                List.of(RedisKeys.couponStock(couponId), RedisKeys.couponUserCount(couponId)),
                String.valueOf(userId), String.valueOf(coupon.getPerUserLimit()));
        int code = result == null ? RECEIVE_NOT_INIT : result.intValue();
        if (code == RECEIVE_EMPTY) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH, "优惠券已领完");
        }
        if (code == RECEIVE_OVER_LIMIT) {
            throw new BizException(ErrorCode.OVER_LIMIT, "已达到限领数量");
        }
        if (code != RECEIVE_SUCCESS) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "优惠券尚未开始发放");
        }
        // Hash 在首次 HINCRBY 时才创建，补一次 TTL
        stringRedisTemplate.expireAt(RedisKeys.couponUserCount(couponId),
                Date.from(coupon.getValidEnd().plusDays(1)
                        .atZone(ZoneId.systemDefault()).toInstant()));

        int rows = couponMapper.update(null, Wrappers.<Coupon>lambdaUpdate()
                .eq(Coupon::getId, couponId)
                .gt(Coupon::getRemain, 0)
                .setSql("remain = remain - 1"));
        if (rows == 0) {
            // DB 已无库存，回滚 Redis 预扣
            stringRedisTemplate.opsForValue().increment(RedisKeys.couponStock(couponId));
            stringRedisTemplate.opsForHash().increment(RedisKeys.couponUserCount(couponId), String.valueOf(userId), -1);
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH, "优惠券已领完");
        }

        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setStatus(0);
        userCoupon.setReceiveTime(now);
        userCoupon.setExpireTime(coupon.getValidEnd());
        userCouponMapper.insert(userCoupon);
        return userCoupon.getId();
    }

    public List<UserCouponVO> myCoupons(Long userId, Integer status) {
        List<UserCoupon> userCoupons = userCouponMapper.selectList(Wrappers.<UserCoupon>lambdaQuery()
                .eq(UserCoupon::getUserId, userId)
                .eq(status != null, UserCoupon::getStatus, status)
                .orderByDesc(UserCoupon::getId));
        if (userCoupons.isEmpty()) {
            return List.of();
        }
        Set<Long> couponIds = userCoupons.stream().map(UserCoupon::getCouponId).collect(Collectors.toSet());
        List<Coupon> coupons = couponMapper.selectBatchIds(couponIds);
        java.util.Map<Long, Coupon> couponMap = coupons.stream()
                .collect(Collectors.toMap(Coupon::getId, c -> c));
        List<UserCouponVO> result = new ArrayList<>();
        for (UserCoupon userCoupon : userCoupons) {
            Coupon coupon = couponMap.get(userCoupon.getCouponId());
            if (coupon == null) {
                continue;
            }
            UserCouponVO vo = new UserCouponVO();
            vo.setId(userCoupon.getId());
            vo.setCouponId(coupon.getId());
            vo.setStallId(coupon.getStallId());
            vo.setCouponName(coupon.getName());
            vo.setType(coupon.getType());
            vo.setThresholdAmount(coupon.getThresholdAmount());
            vo.setDiscountAmount(coupon.getDiscountAmount());
            vo.setDiscountRate(coupon.getDiscountRate());
            int displayStatus = userCoupon.getStatus();
            if (displayStatus == 0 && userCoupon.getExpireTime() != null
                    && userCoupon.getExpireTime().isBefore(LocalDateTime.now())) {
                displayStatus = 2;
            }
            vo.setStatus(displayStatus);
            vo.setOrderNo(userCoupon.getOrderNo());
            vo.setExpireTime(userCoupon.getExpireTime());
            result.add(vo);
        }
        return result;
    }

    /* ==================== 商户端 ==================== */

    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, CouponSaveRequest request) {
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        if (!request.getValidStart().isBefore(request.getValidEnd())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "生效时间必须早于失效时间");
        }
        Coupon coupon = new Coupon();
        coupon.setStallId(stall.getId());
        coupon.setName(request.getName());
        coupon.setType(request.getType());
        coupon.setThresholdAmount(request.getThresholdAmount() == null
                ? BigDecimal.ZERO : request.getThresholdAmount());
        coupon.setDiscountAmount(request.getDiscountAmount());
        coupon.setDiscountRate(request.getDiscountRate());
        coupon.setTotal(request.getTotal() == null ? 0 : request.getTotal());
        coupon.setRemain(coupon.getTotal());
        coupon.setPerUserLimit(request.getPerUserLimit() == null ? 1 : request.getPerUserLimit());
        coupon.setValidStart(request.getValidStart());
        coupon.setValidEnd(request.getValidEnd());
        coupon.setStatus(1);
        couponMapper.insert(coupon);
        initStock(coupon);
        return coupon.getId();
    }

    public List<CouponVO> merchantCoupons(Long userId) {
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        return couponMapper.selectList(Wrappers.<Coupon>lambdaQuery()
                        .eq(Coupon::getStallId, stall.getId())
                        .orderByDesc(Coupon::getId))
                .stream().map(this::toVO).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long userId, Long couponId, Integer status) {
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || !stall.getId().equals(coupon.getStallId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权操作该优惠券");
        }
        coupon.setStatus(status);
        couponMapper.updateById(coupon);
    }

    /* ==================== 内部接口（交易服务调用） ==================== */

    @Transactional(rollbackFor = Exception.class)
    public BigDecimal lock(Long userCouponId, CouponLockRequest request) {
        UserCoupon userCoupon = userCouponMapper.selectById(userCouponId);
        if (userCoupon == null) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "优惠券不存在");
        }
        if (!userCoupon.getUserId().equals(request.getUserId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "优惠券不属于当前用户");
        }
        if (userCoupon.getStatus() == null || userCoupon.getStatus() != 0) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已使用或已锁定");
        }
        if (userCoupon.getExpireTime() != null && userCoupon.getExpireTime().isBefore(LocalDateTime.now())) {
            userCoupon.setStatus(2);
            userCouponMapper.updateById(userCoupon);
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已过期");
        }
        Coupon coupon = couponMapper.selectById(userCoupon.getCouponId());
        if (coupon == null || coupon.getStatus() == null || coupon.getStatus() != 1) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "优惠券不可用");
        }
        if (coupon.getStallId() != null && coupon.getStallId() != 0
                && !coupon.getStallId().equals(request.getStallId())) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "该券不适用于当前摊位");
        }
        BigDecimal threshold = coupon.getThresholdAmount() == null
                ? BigDecimal.ZERO : coupon.getThresholdAmount();
        if (request.getAmount() == null || request.getAmount().compareTo(threshold) < 0) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "未达到使用门槛");
        }
        BigDecimal discount = calcDiscount(coupon, request.getAmount());

        int rows = userCouponMapper.update(null, Wrappers.<UserCoupon>lambdaUpdate()
                .eq(UserCoupon::getId, userCouponId)
                .eq(UserCoupon::getStatus, 0)
                .set(UserCoupon::getStatus, 3)
                .set(UserCoupon::getOrderNo, request.getOrderNo()));
        if (rows == 0) {
            throw new BizException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已被占用");
        }
        return discount;
    }

    @Transactional(rollbackFor = Exception.class)
    public void release(Long userCouponId, String orderNo) {
        userCouponMapper.update(null, Wrappers.<UserCoupon>lambdaUpdate()
                .eq(UserCoupon::getId, userCouponId)
                .eq(UserCoupon::getStatus, 3)
                .eq(StringUtils.hasText(orderNo), UserCoupon::getOrderNo, orderNo)
                .set(UserCoupon::getStatus, 0)
                .set(UserCoupon::getOrderNo, null));
    }

    @Transactional(rollbackFor = Exception.class)
    public void use(Long userCouponId, String orderNo) {
        if (userCouponId == null) {
            return;
        }
        UserCoupon userCoupon = userCouponMapper.selectById(userCouponId);
        if (userCoupon == null || (userCoupon.getStatus() != null && userCoupon.getStatus() == 1)) {
            return;
        }
        userCouponMapper.update(null, Wrappers.<UserCoupon>lambdaUpdate()
                .eq(UserCoupon::getId, userCouponId)
                .ne(UserCoupon::getStatus, 1)
                .set(UserCoupon::getStatus, 1)
                .set(UserCoupon::getUseTime, LocalDateTime.now())
                .set(UserCoupon::getOrderNo, orderNo));
    }

    /* ==================== 内部支撑 ==================== */

    public void initStock(Coupon coupon) {
        String stockKey = RedisKeys.couponStock(coupon.getId());
        stringRedisTemplate.opsForValue().setIfAbsent(stockKey, String.valueOf(coupon.getRemain()));
        Date expireAt = Date.from(coupon.getValidEnd().plusDays(1)
                .atZone(ZoneId.systemDefault()).toInstant());
        stringRedisTemplate.expireAt(stockKey, expireAt);
        stringRedisTemplate.expireAt(RedisKeys.couponUserCount(coupon.getId()), expireAt);
    }

    public int expireCoupons() {
        int rows = userCouponMapper.update(null, Wrappers.<UserCoupon>lambdaUpdate()
                .eq(UserCoupon::getStatus, 0)
                .lt(UserCoupon::getExpireTime, LocalDateTime.now())
                .set(UserCoupon::getStatus, 2));
        if (rows > 0) {
            log.info("过期处理用户券 {} 张", rows);
        }
        return rows;
    }

    private BigDecimal calcDiscount(Coupon coupon, BigDecimal amount) {
        if (coupon.getType() != null && coupon.getType() == 1) {
            BigDecimal discount = coupon.getDiscountAmount() == null
                    ? BigDecimal.ZERO : coupon.getDiscountAmount();
            return discount.min(amount);
        }
        if (coupon.getType() != null && coupon.getType() == 2 && coupon.getDiscountRate() != null) {
            BigDecimal rate = BigDecimal.ONE.subtract(coupon.getDiscountRate());
            if (rate.compareTo(BigDecimal.ZERO) < 0) {
                rate = BigDecimal.ZERO;
            }
            return amount.multiply(rate).setScale(2, RoundingMode.HALF_UP).min(amount);
        }
        return BigDecimal.ZERO;
    }

    private CouponVO toVO(Coupon coupon) {
        CouponVO vo = new CouponVO();
        vo.setId(coupon.getId());
        vo.setStallId(coupon.getStallId());
        vo.setName(coupon.getName());
        vo.setType(coupon.getType());
        vo.setThresholdAmount(coupon.getThresholdAmount());
        vo.setDiscountAmount(coupon.getDiscountAmount());
        vo.setDiscountRate(coupon.getDiscountRate());
        vo.setTotal(coupon.getTotal());
        vo.setRemain(coupon.getRemain());
        vo.setPerUserLimit(coupon.getPerUserLimit());
        vo.setValidStart(coupon.getValidStart());
        vo.setValidEnd(coupon.getValidEnd());
        vo.setStatus(coupon.getStatus());
        return vo;
    }
}