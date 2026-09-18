package com.cloudstalls.common.util;

/**
 * Redis Key 统一收口：避免各服务各写一套前缀，面试时也能一页讲清 Redis 用法
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    /* ========== 认证 ========== */
    public static String smsCode(String phone) {
        return "auth:sms:" + phone;
    }

    public static String smsLimit(String phone) {
        return "auth:sms:limit:" + phone;
    }

    /** 登录态版本号：登出时 INCR，旧 token 立即失效 */
    public static String tokenVersion(Long userId) {
        return "auth:token:" + userId;
    }

    /* ========== 摊位缓存 ========== */
    public static String stallDetail(Long stallId) {
        return "cache:stall:detail:" + stallId;
    }

    public static String stallNull(Long stallId) {
        return "cache:null:stall:" + stallId;
    }

    public static String stallLock(Long stallId) {
        return "lock:stall:detail:" + stallId;
    }

    public static String bloomStall() {
        return "bloom:stall";
    }

    /* ========== 时段产能 ========== */
    public static String slotStock(Long slotId) {
        return "stock:slot:" + slotId;
    }

    public static String slotUser(Long slotId) {
        return "stock:slot:" + slotId + ":user";
    }

    public static String slotLock(Long slotId) {
        return "lock:slot:" + slotId;
    }

    /* ========== 订单 ========== */
    public static String orderIdem(Long userId, String idempotencyKey) {
        return "idem:order:" + userId + ":" + idempotencyKey;
    }

    public static String orderNoSeq(String yyyyMMdd) {
        return "order:no:seq:" + yyyyMMdd;
    }

    public static String pickupNo(Long stallId, String yyyyMMdd) {
        return "pickup:" + stallId + ":" + yyyyMMdd;
    }

    /* ========== 统计类 ========== */
    public static String uvMarket(Long marketId, String yyyyMMdd) {
        return "uv:market:" + marketId + ":" + yyyyMMdd;
    }

    public static String uvStall(Long stallId, String yyyyMMdd) {
        return "uv:stall:" + stallId + ":" + yyyyMMdd;
    }

    /** 出勤 Bitmap：市集 × 月 */
    public static String attendance(Long marketId, String yyyyMM) {
        return "attend:" + marketId + ":" + yyyyMM;
    }

    /** 今日是否出摊：TTL 到当天 24 点 */
    public static String stallOpen(Long stallId, String yyyyMMdd) {
        return "stall:open:" + stallId + ":" + yyyyMMdd;
    }

    /* ========== 榜单 ========== */
    public static String rankHot(String yyyyMMdd) {
        return "rank:stall:hot:" + yyyyMMdd;
    }

    public static String rankCredit() {
        return "rank:stall:credit";
    }

    /* ========== 优惠券 ========== */
    public static String couponStock(Long couponId) {
        return "coupon:stock:" + couponId;
    }

    public static String couponUsers(Long couponId) {
        return "coupon:user:" + couponId;
    }

    public static String couponUserCount(Long couponId) {
        return "coupon:user:count:" + couponId;
    }
}