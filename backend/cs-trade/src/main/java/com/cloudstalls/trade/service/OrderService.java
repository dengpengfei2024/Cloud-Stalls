package com.cloudstalls.trade.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.api.client.CouponClient;
import com.cloudstalls.api.client.ProductClient;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.CouponLockRequest;
import com.cloudstalls.api.dto.ProductDTO;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.event.OrderPaidEvent;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.common.util.RedisKeys;
import com.cloudstalls.trade.config.RabbitConfig;
import com.cloudstalls.trade.config.TradeProperties;
import com.cloudstalls.trade.dto.OrderCreateRequest;
import com.cloudstalls.trade.dto.OrderItemRequest;
import com.cloudstalls.trade.dto.OrderItemVO;
import com.cloudstalls.trade.dto.OrderVO;
import com.cloudstalls.trade.entity.LocalMessage;
import com.cloudstalls.trade.entity.Order;
import com.cloudstalls.trade.entity.OrderItem;
import com.cloudstalls.trade.entity.PaymentRecord;
import com.cloudstalls.trade.entity.RefundRecord;
import com.cloudstalls.trade.entity.StallSlot;
import com.cloudstalls.trade.enums.OrderStatus;
import com.cloudstalls.trade.mapper.OrderItemMapper;
import com.cloudstalls.trade.mapper.OrderMapper;
import com.cloudstalls.trade.mapper.PaymentRecordMapper;
import com.cloudstalls.trade.mapper.RefundRecordMapper;
import com.cloudstalls.trade.mapper.StallSlotMapper;
import com.cloudstalls.trade.mq.OrderEventPublisher;
import com.cloudstalls.trade.sse.SseEmitterManager;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 订单主流程：
 * 幂等 -> 校验时段/摊位/商品 -> 锁券 -> Lua 扣产能 -> 落单（订单 + 明细 + 日志 + 本地消息）-> 延迟队列
 * 状态流转全部走 CAS（WHERE status = from），保证超时取消与支付回调并发时只有一方成功。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final StallSlotMapper slotMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final OrderTxService orderTxService;
    private final LocalMessageService localMessageService;
    private final OrderEventPublisher eventPublisher;
    private final SseEmitterManager sseEmitterManager;
    private final StockService stockService;
    private final SlotService slotService;
    private final FundFlowService fundFlowService;
    private final StallClient stallClient;
    private final ProductClient productClient;
    private final CouponClient couponClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final TradeProperties tradeProperties;

    /* ==================== 下单 ==================== */

    @GlobalTransactional(name = "create-order", rollbackFor = Exception.class)
    public OrderVO create(Long userId, String idempotencyKey, OrderCreateRequest request) {
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "缺少 Idempotency-Key 请求头");
        }
        if (idempotencyKey.length() > 64) {
            throw new BizException(ErrorCode.PARAM_ERROR, "Idempotency-Key 过长");
        }
        String idemKey = RedisKeys.orderIdem(userId, idempotencyKey);
        String cached = stringRedisTemplate.opsForValue().get(idemKey);
        if ("PENDING".equals(cached)) {
            throw new BizException(ErrorCode.REPEAT_SUBMIT, "订单正在创建中，请勿重复提交");
        }
        if (cached != null && cached.startsWith("ORDER:")) {
            return detail(cached.substring(6), userId);
        }
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(idemKey, "PENDING", Duration.ofMinutes(5));
        if (!Boolean.TRUE.equals(acquired)) {
            throw new BizException(ErrorCode.REPEAT_SUBMIT, "请勿重复提交");
        }

        String orderNo = null;
        Long couponId = request.getUserCouponId();
        boolean couponLocked = false;
        boolean stockDeducted = false;
        try {
            StallSlot slot = validateSlot(request);
            StallDTO stall = FeignResults.require(stallClient.getStall(request.getStallId()));
            validateStall(stall);

            List<OrderItemRequest> requestItems = request.getItems();
            List<Long> productIds = requestItems.stream()
                    .map(OrderItemRequest::getProductId).distinct().toList();
            List<ProductDTO> products = FeignResults.require(productClient.batchGet(productIds));
            Map<Long, ProductDTO> productMap = new LinkedHashMap<>();
            products.forEach(product -> productMap.put(product.getId(), product));

            BigDecimal total = ZERO;
            List<OrderItem> items = new ArrayList<>();
            for (OrderItemRequest requestItem : requestItems) {
                ProductDTO product = productMap.get(requestItem.getProductId());
                if (product == null) {
                    throw new BizException(ErrorCode.NOT_FOUND, "商品不存在: " + requestItem.getProductId());
                }
                if (!request.getStallId().equals(product.getStallId())) {
                    throw new BizException(ErrorCode.PARAM_ERROR, "商品不属于该摊位");
                }
                if (product.getStatus() == null || product.getStatus() != 1) {
                    throw new BizException(ErrorCode.PARAM_ERROR, "商品已下架: " + product.getName());
                }
                BigDecimal amount = product.getPrice()
                        .multiply(BigDecimal.valueOf(requestItem.getQuantity()))
                        .setScale(2, RoundingMode.HALF_UP);
                total = total.add(amount);

                OrderItem item = new OrderItem();
                item.setProductId(product.getId());
                item.setProductName(product.getName());
                item.setProductCover(product.getCover());
                item.setPrice(product.getPrice());
                item.setQuantity(requestItem.getQuantity());
                item.setAmount(amount);
                try {
                    item.setSnapshot(objectMapper.writeValueAsString(product));
                } catch (Exception e) {
                    throw new BizException(ErrorCode.SYSTEM_ERROR, "商品快照序列化失败");
                }
                items.add(item);
            }

            orderNo = nextOrderNo();

            BigDecimal discount = ZERO;
            if (couponId != null) {
                CouponLockRequest lockRequest = new CouponLockRequest();
                lockRequest.setUserId(userId);
                lockRequest.setStallId(request.getStallId());
                lockRequest.setAmount(total);
                lockRequest.setOrderNo(orderNo);
                discount = FeignResults.require(couponClient.lock(couponId, lockRequest));
                couponLocked = true;
                if (discount == null || discount.compareTo(BigDecimal.ZERO) < 0) {
                    discount = ZERO;
                }
                if (discount.compareTo(total) > 0) {
                    discount = total;
                }
            }

            // 分时产能按「单」扣减，同一用户在该时段限购
            int stockResult = stockService.deduct(slot.getId(), userId, 1, tradeProperties.getPerUserLimit());
            if (stockResult == StockService.NOT_INITIALIZED) {
                // 服务刚启动、定时任务还没初始化时，按需补一次
                stockService.initIfAbsent(slot);
                stockResult = stockService.deduct(slot.getId(), userId, 1, tradeProperties.getPerUserLimit());
            }
            if (stockResult == StockService.STOCK_EMPTY) {
                throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
            }
            if (stockResult == StockService.OVER_LIMIT) {
                throw new BizException(ErrorCode.OVER_LIMIT);
            }
            if (stockResult == StockService.NOT_INITIALIZED) {
                throw new BizException(ErrorCode.STOCK_NOT_ENOUGH, "时段库存未初始化，请稍后再试");
            }
            stockDeducted = true;

            Order order = new Order();
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setMarketId(stall.getMarketId());
            order.setStallId(request.getStallId());
            order.setSlotId(slot.getId());
            order.setTotalAmount(total);
            order.setDiscountAmount(discount);
            order.setPayAmount(total.subtract(discount));
            order.setUserCouponId(couponId);
            order.setStatus(OrderStatus.WAIT_PAY.getCode());
            order.setRemark(request.getRemark());
            order.setIdempotencyKey(idempotencyKey);

            LocalMessage createdMessage = orderTxService.saveNewOrder(order, items);

            // 事务已提交：投递消息 + 发送延迟取消消息（失败由本地消息表重试 / 定时兜底）
            publishQuietly(createdMessage);
            sendDelayQuietly(orderNo);
            try {
                stringRedisTemplate.opsForValue().set(idemKey, "ORDER:" + orderNo, Duration.ofHours(24));
            } catch (Exception e) {
                log.warn("写入下单幂等结果失败，不影响已创建的订单 orderNo={}", orderNo, e);
            }
            return toVO(order, items, stall.getName());

        } catch (DuplicateKeyException e) {
            // 数据库唯一键兜底：同一 Idempotency-Key 已落单，回滚本次预扣并返回已有订单
            if (stockDeducted) {
                stockService.restore(request.getSlotId(), userId, 1);
            }
            if (couponLocked) {
                releaseCoupon(couponId, orderNo);
            }
            Order exist = orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                    .eq(Order::getUserId, userId)
                    .eq(Order::getIdempotencyKey, idempotencyKey)
                    .last("LIMIT 1"));
            if (exist != null) {
                stringRedisTemplate.opsForValue().set(idemKey, "ORDER:" + exist.getOrderNo(), Duration.ofHours(24));
                return detail(exist.getOrderNo(), userId);
            }
            stringRedisTemplate.delete(idemKey);
            throw new BizException(ErrorCode.REPEAT_SUBMIT);
        } catch (RuntimeException e) {
            if (stockDeducted) {
                stockService.restore(request.getSlotId(), userId, 1);
            }
            if (couponLocked) {
                releaseCoupon(couponId, orderNo);
            }
            stringRedisTemplate.delete(idemKey);
            throw e;
        }
    }

    /* ==================== 查询 ==================== */

    public OrderVO detail(String orderNo, Long userId) {
        Order order = requireByNo(orderNo);
        if (userId != null && !order.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看该订单");
        }
        List<OrderItem> items = listItems(order.getId());
        return toVO(order, items, stallNameQuietly(order.getStallId()));
    }

    public OrderVO detailForMerchant(String orderNo, Long merchantUserId) {
        StallDTO stall = currentStall(merchantUserId);
        Order order = requireByNo(orderNo);
        if (!stall.getId().equals(order.getStallId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权操作该订单");
        }
        return toVO(order, listItems(order.getId()), stall.getName());
    }

    public PageResult<OrderVO> userPage(Long userId, Integer status, PageQuery query) {
        Page<Order> page = orderMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Order>lambdaQuery()
                        .eq(Order::getUserId, userId)
                        .eq(status != null, Order::getStatus, status)
                        .orderByDesc(Order::getCreateTime));
        return toPageResult(page);
    }

    public PageResult<OrderVO> merchantPage(Long userId, Integer status, PageQuery query) {
        StallDTO stall = currentStall(userId);
        Page<Order> page = orderMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Order>lambdaQuery()
                        .eq(Order::getStallId, stall.getId())
                        .eq(status != null, Order::getStatus, status)
                        .orderByDesc(Order::getCreateTime));
        return toPageResult(page);
    }

    /* ==================== 支付与状态流转 ==================== */

    @Transactional(rollbackFor = Exception.class)
    public void paySuccess(String orderNo, String channel, String tradeNo, BigDecimal amount) {
        Order order = requireByNo(orderNo);
        if (order.getStatus() >= OrderStatus.PAID.getCode() && order.getStatus() <= OrderStatus.FINISHED.getCode()) {
            return; // 重复回调，直接成功（幂等）
        }
        if (order.getStatus() != OrderStatus.WAIT_PAY.getCode()) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        if (amount == null || amount.compareTo(order.getPayAmount()) != 0) {
            throw new BizException(ErrorCode.PAY_SIGN_ERROR, "回调金额与订单金额不一致");
        }
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getStatus, OrderStatus.WAIT_PAY.getCode())
                .set(Order::getStatus, OrderStatus.PAID.getCode())
                .set(Order::getPayChannel, channel)
                .set(Order::getPayTime, LocalDateTime.now()));
        if (rows == 0) {
            Order latest = requireByNo(orderNo);
            if (latest.getStatus() >= OrderStatus.PAID.getCode()
                    && latest.getStatus() <= OrderStatus.FINISHED.getCode()) {
                return;
            }
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        slotMapper.increaseSold(order.getSlotId());
        orderTxService.insertLog(orderNo, OrderStatus.WAIT_PAY.getCode(), OrderStatus.PAID.getCode(),
                "PAY", "支付成功 " + tradeNo);

        Order paid = requireByNo(orderNo);
        fundFlowService.recordPay(paid, tradeNo);
        List<OrderItem> items = listItems(paid.getId());
        publishPaidEvent(paid, items);
        afterCommit(() -> publishStatus(paid));
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, String orderNo, String reason) {
        Order order = requireByNo(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权取消该订单");
        }
        if (order.getStatus() == OrderStatus.CANCELED.getCode()) {
            return;
        }
        if (order.getStatus() != OrderStatus.WAIT_PAY.getCode()) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "已支付订单请联系摊主退款");
        }
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getStatus, OrderStatus.WAIT_PAY.getCode())
                .set(Order::getStatus, OrderStatus.CANCELED.getCode())
                .set(Order::getCancelTime, LocalDateTime.now())
                .set(Order::getCancelReason, StringUtils.hasText(reason) ? reason : "用户取消"));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        rollbackStockAndCoupon(order);
        orderTxService.insertLog(orderNo, OrderStatus.WAIT_PAY.getCode(), OrderStatus.CANCELED.getCode(),
                "USER", "用户取消");
        Order latest = requireByNo(orderNo);
        afterCommit(() -> publishStatus(latest));
    }

    /**
     * 延迟队列 / 定时任务调用：只处理待支付订单，天然幂等
     */
    @Transactional(rollbackFor = Exception.class)
    public void timeout(String orderNo) {
        Order order = orderMapper.selectByOrderNoGlobal(orderNo);
        if (order == null || order.getStatus() != OrderStatus.WAIT_PAY.getCode()) {
            return;
        }
        if (order.getTenantId() != null) {
            TenantContext.set(order.getTenantId());
        }
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getStatus, OrderStatus.WAIT_PAY.getCode())
                .set(Order::getStatus, OrderStatus.CANCELED.getCode())
                .set(Order::getCancelTime, LocalDateTime.now())
                .set(Order::getCancelReason, "超时未支付"));
        if (rows == 0) {
            return;
        }
        rollbackStockAndCoupon(order);
        orderTxService.insertLog(orderNo, OrderStatus.WAIT_PAY.getCode(), OrderStatus.CANCELED.getCode(),
                "SYSTEM", "超时未支付自动取消");
        Order latest = requireByNo(orderNo);
        afterCommit(() -> publishStatus(latest));
    }

    @Transactional(rollbackFor = Exception.class)
    public void accept(Long userId, String orderNo) {
        merchantTransit(userId, orderNo, OrderStatus.PAID, OrderStatus.ACCEPTED, "接单");
    }

    @Transactional(rollbackFor = Exception.class)
    public void startMaking(Long userId, String orderNo) {
        merchantTransit(userId, orderNo, OrderStatus.ACCEPTED, OrderStatus.MAKING, "开始制作");
    }

    @Transactional(rollbackFor = Exception.class)
    public void ready(Long userId, String orderNo) {
        Order order = requireMerchantOrder(userId, orderNo);
        if (order.getStatus() != OrderStatus.MAKING.getCode()
                && order.getStatus() != OrderStatus.ACCEPTED.getCode()) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int pickupNo = nextPickupNo(order.getStallId());
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .in(Order::getStatus, OrderStatus.ACCEPTED.getCode(), OrderStatus.MAKING.getCode())
                .set(Order::getStatus, OrderStatus.READY.getCode())
                .set(Order::getPickupNo, pickupNo));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        orderTxService.insertLog(orderNo, order.getStatus(), OrderStatus.READY.getCode(),
                "MERCHANT", "制作完成，取餐号 " + pickupText(pickupNo));
        Order latest = requireByNo(orderNo);
        afterCommit(() -> publishStatus(latest));
    }

    @Transactional(rollbackFor = Exception.class)
    public void complete(Long userId, String orderNo) {
        Order order = requireMerchantOrder(userId, orderNo);
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getStatus, OrderStatus.READY.getCode())
                .set(Order::getStatus, OrderStatus.FINISHED.getCode())
                .set(Order::getFinishTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        orderTxService.insertLog(orderNo, OrderStatus.READY.getCode(), OrderStatus.FINISHED.getCode(),
                "MERCHANT", "订单完成");
        Order latest = requireByNo(orderNo);
        afterCommit(() -> publishStatus(latest));
    }

    @Transactional(rollbackFor = Exception.class)
    public void reject(Long userId, String orderNo, String reason) {
        Order order = requireMerchantOrder(userId, orderNo);
        if (order.getStatus() != OrderStatus.PAID.getCode()
                && order.getStatus() != OrderStatus.ACCEPTED.getCode()
                && order.getStatus() != OrderStatus.MAKING.getCode()) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .in(Order::getStatus, OrderStatus.PAID.getCode(),
                        OrderStatus.ACCEPTED.getCode(), OrderStatus.MAKING.getCode())
                .set(Order::getStatus, OrderStatus.REFUNDING.getCode()));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getStatus, OrderStatus.REFUNDING.getCode())
                .set(Order::getStatus, OrderStatus.REFUNDED.getCode())
                .set(Order::getRefundTime, LocalDateTime.now()));

        PaymentRecord payment = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderNo, orderNo)
                .eq(PaymentRecord::getStatus, 1)
                .orderByDesc(PaymentRecord::getId)
                .last("LIMIT 1"));
        if (payment != null) {
            payment.setStatus(3);
            paymentRecordMapper.updateById(payment);
        }

        RefundRecord refund = new RefundRecord();
        refund.setTenantId(order.getTenantId());
        refund.setOrderNo(orderNo);
        refund.setRefundNo("RF" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        refund.setUserId(order.getUserId());
        refund.setStallId(order.getStallId());
        refund.setAmount(order.getPayAmount());
        refund.setReason(StringUtils.hasText(reason) ? reason : "摊主拒单");
        refund.setStatus(2);
        refund.setFromStatus(order.getStatus());
        refund.setChannel("MOCK");
        refund.setOperator("MERCHANT");
        refund.setApplyTime(LocalDateTime.now());
        refund.setAuditTime(LocalDateTime.now());
        refund.setRefundTime(LocalDateTime.now());
        refund.setAuditRemark("摊主拒单，自动退款");
        refundRecordMapper.insert(refund);
        fundFlowService.recordRefund(order, refund);

        rollbackStockAndCoupon(order);
        orderTxService.insertLog(orderNo, order.getStatus(), OrderStatus.REFUNDED.getCode(),
                "MERCHANT", "拒单退款: " + refund.getReason());
        Order latest = requireByNo(orderNo);
        afterCommit(() -> publishStatus(latest));
    }

    /* ==================== 内部支撑 ==================== */

    public Order requireByNo(String orderNo) {
        Order order = orderMapper.selectByOrderNoGlobal(orderNo);
        if (order == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        // 回调/消费者没有用户上下文，按订单归属回填租户，保证后续更新命中正确租户
        if (order.getTenantId() != null) {
            TenantContext.set(order.getTenantId());
        }
        return order;
    }

    public List<Order> listTimeoutCandidates(int minutes, int limit) {
        return orderMapper.selectTimeoutCandidates(
                LocalDateTime.now().minusMinutes(minutes), limit);
    }

    private StallSlot validateSlot(OrderCreateRequest request) {
        StallSlot slot = slotService.require(request.getSlotId());
        if (!slot.getStallId().equals(request.getStallId())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "时段不属于该摊位");
        }
        if (slot.getStatus() == null || slot.getStatus() != 1) {
            throw new BizException(ErrorCode.STALL_NOT_OPEN, "该时段已关闭");
        }
        LocalDate today = LocalDate.now();
        if (slot.getSlotDate().isBefore(today)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该时段已结束");
        }
        if (slot.getSlotDate().isEqual(today) && slot.getEndTime().isBefore(LocalTime.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "该时段已结束");
        }
        return slot;
    }

    private void validateStall(StallDTO stall) {
        if (stall.getStatus() == null || stall.getStatus() != 1) {
            throw new BizException(ErrorCode.STALL_NOT_OPEN);
        }
        if (stall.getSubscriptionType() == null || stall.getSubscriptionType() != 2) {
            throw new BizException(ErrorCode.PACKAGE_NO_PERMISSION, "摊位为展示版，暂不能接单");
        }
    }

    private void merchantTransit(Long userId, String orderNo, OrderStatus from, OrderStatus to, String remark) {
        Order order = requireMerchantOrder(userId, orderNo);
        if (order.getStatus() != from.getCode()) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getStatus, from.getCode())
                .set(Order::getStatus, to.getCode()));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        orderTxService.insertLog(orderNo, from.getCode(), to.getCode(), "MERCHANT", remark);
        Order latest = requireByNo(orderNo);
        afterCommit(() -> publishStatus(latest));
    }

    private Order requireMerchantOrder(Long userId, String orderNo) {
        StallDTO stall = currentStall(userId);
        Order order = requireByNo(orderNo);
        if (!stall.getId().equals(order.getStallId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权操作该订单");
        }
        return order;
    }

    private StallDTO currentStall(Long userId) {
        return FeignResults.require(stallClient.getStallByOwner(userId));
    }

    private void rollbackStockAndCoupon(Order order) {
        if (order.getSlotId() != null) {
            stockService.restore(order.getSlotId(), order.getUserId(), 1);
            slotMapper.decreaseSold(order.getSlotId());
        }
        releaseCoupon(order.getUserCouponId(), order.getOrderNo());
    }

    private void releaseCoupon(Long userCouponId, String orderNo) {
        if (userCouponId == null) {
            return;
        }
        try {
            couponClient.release(userCouponId, orderNo);
        } catch (Exception e) {
            // 券释放失败不影响取消主流程，由对账任务兜底
            log.warn("释放优惠券失败 userCouponId={}, orderNo={}", userCouponId, orderNo, e);
        }
    }

    private void publishPaidEvent(Order order, List<OrderItem> items) {
        OrderPaidEvent event = new OrderPaidEvent();
        event.setOrderNo(order.getOrderNo());
        event.setUserId(order.getUserId());
        event.setTenantId(null);
        event.setMarketId(order.getMarketId());
        event.setStallId(order.getStallId());
        event.setUserCouponId(order.getUserCouponId());
        event.setPayAmount(order.getPayAmount());
        event.setPayTime(order.getPayTime());
        event.setPayChannel(order.getPayChannel());
        for (OrderItem item : items) {
            OrderPaidEvent.Item eventItem = new OrderPaidEvent.Item();
            eventItem.setProductId(item.getProductId());
            eventItem.setProductName(item.getProductName());
            eventItem.setQuantity(item.getQuantity());
            eventItem.setAmount(item.getAmount());
            event.getItems().add(eventItem);
        }
        try {
            LocalMessage message = localMessageService.create(RabbitConfig.ORDER_EXCHANGE,
                    RabbitConfig.ROUTING_ORDER_PAID, objectMapper.writeValueAsString(event));
            localMessageService.save(message);
            afterCommit(() -> publishQuietly(message));
        } catch (Exception e) {
            log.error("构建支付成功消息失败 orderNo={}", order.getOrderNo(), e);
        }
    }

    private void publishStatus(Order order) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderNo", order.getOrderNo());
        payload.put("status", order.getStatus());
        payload.put("statusText", OrderStatus.labelOf(order.getStatus()));
        payload.put("pickupNo", order.getPickupNo());
        payload.put("pickupNoText", pickupText(order.getPickupNo()));
        sseEmitterManager.publish(order.getOrderNo(), payload);
    }

    private void publishQuietly(LocalMessage message) {
        try {
            eventPublisher.publish(message);
        } catch (Exception e) {
            // 本地消息表留痕，定时任务会重投
            log.error("消息投递失败，等待重试 msgId={}", message.getMsgId(), e);
        }
    }

    private void sendDelayQuietly(String orderNo) {
        try {
            eventPublisher.sendDelay(orderNo);
        } catch (Exception e) {
            log.error("延迟消息发送失败，将由定时任务兜底 orderNo={}", orderNo, e);
        }
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private String nextOrderNo() {
        String date = LocalDate.now().format(DATE_FMT);
        String key = RedisKeys.orderNoSeq(date);
        Long seq = stringRedisTemplate.opsForValue().increment(key);
        stringRedisTemplate.expire(key, Duration.ofDays(2));
        return "CS" + date + String.format("%06d", seq == null ? 1 : seq);
    }

    private int nextPickupNo(Long stallId) {
        String date = LocalDate.now().format(DATE_FMT);
        String key = RedisKeys.pickupNo(stallId, date);
        Long seq = stringRedisTemplate.opsForValue().increment(key);
        stringRedisTemplate.expire(key, Duration.ofDays(2));
        return (int) ((seq == null ? 1 : seq) % 1000);
    }

    private String pickupText(Integer pickupNo) {
        return pickupNo == null ? null : tradeProperties.getPickupPrefix() + String.format("%03d", pickupNo);
    }

    private List<OrderItem> listItems(Long orderId) {
        return orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getId));
    }

    private String stallNameQuietly(Long stallId) {
        try {
            StallDTO stall = FeignResults.require(stallClient.getStall(stallId));
            return stall == null ? null : stall.getName();
        } catch (Exception e) {
            return null;
        }
    }

    private PageResult<OrderVO> toPageResult(Page<Order> page) {
        List<Order> orders = page.getRecords();
        Map<Long, List<OrderItem>> itemMap = new LinkedHashMap<>();
        if (!orders.isEmpty()) {
            List<Long> ids = orders.stream().map(Order::getId).toList();
            List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                    .in(OrderItem::getOrderId, ids));
            items.forEach(item -> itemMap.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(item));
        }
        List<OrderVO> list = orders.stream()
                .map(order -> toVO(order, itemMap.getOrDefault(order.getId(), List.of()), null))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private OrderVO toVO(Order order, List<OrderItem> items, String stallName) {
        OrderVO vo = new OrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setMarketId(order.getMarketId());
        vo.setStallId(order.getStallId());
        vo.setStallName(stallName);
        vo.setSlotId(order.getSlotId());
        vo.setPickupNo(order.getPickupNo());
        vo.setPickupNoText(pickupText(order.getPickupNo()));
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setUserCouponId(order.getUserCouponId());
        vo.setStatus(order.getStatus());
        vo.setStatusText(OrderStatus.labelOf(order.getStatus()));
        vo.setPayChannel(order.getPayChannel());
        vo.setPayTime(order.getPayTime());
        vo.setFinishTime(order.getFinishTime());
        vo.setRefundTime(order.getRefundTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setCancelReason(order.getCancelReason());
        vo.setRemark(order.getRemark());
        vo.setCreateTime(order.getCreateTime());
        for (OrderItem item : items) {
            OrderItemVO itemVO = new OrderItemVO();
            itemVO.setProductId(item.getProductId());
            itemVO.setProductName(item.getProductName());
            itemVO.setProductCover(item.getProductCover());
            itemVO.setPrice(item.getPrice());
            itemVO.setQuantity(item.getQuantity());
            itemVO.setAmount(item.getAmount());
            vo.getItems().add(itemVO);
        }
        return vo;
    }
}