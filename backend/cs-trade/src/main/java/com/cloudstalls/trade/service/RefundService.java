package com.cloudstalls.trade.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.api.client.CouponClient;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.trade.entity.Order;
import com.cloudstalls.trade.entity.PaymentRecord;
import com.cloudstalls.trade.entity.RefundRecord;
import com.cloudstalls.trade.enums.OrderStatus;
import com.cloudstalls.trade.enums.RefundStatus;
import com.cloudstalls.trade.mapper.OrderMapper;
import com.cloudstalls.trade.mapper.PaymentRecordMapper;
import com.cloudstalls.trade.mapper.RefundRecordMapper;
import com.cloudstalls.trade.mapper.StallSlotMapper;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 退款闭环：
 * 用户申请 -> 商户/平台审核 -> 模拟渠道退款 -> 更新订单/支付单/资金流水。
 * 只要订单已支付且未完成，都可以发起；退款成功后回补产能与优惠券。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundService {

    private final OrderMapper orderMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final StallSlotMapper slotMapper;
    private final StockService stockService;
    private final CouponClient couponClient;
    private final StallClient stallClient;
    private final FundFlowService fundFlowService;
    private final OrderTxService orderTxService;

    @Transactional(rollbackFor = Exception.class)
    public RefundRecord apply(Long userId, String orderNo, String reason) {
        Order order = requireOrder(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权申请该订单退款");
        }
        if (!refundable(order.getStatus())) {
            throw new BizException(ErrorCode.REFUND_NOT_ALLOWED, "当前订单状态不支持退款");
        }
        Long active = refundRecordMapper.selectCount(Wrappers.<RefundRecord>lambdaQuery()
                .eq(RefundRecord::getOrderNo, orderNo)
                .in(RefundRecord::getStatus, RefundStatus.PENDING.getCode(), RefundStatus.REFUNDING.getCode()));
        if (active != null && active > 0) {
            throw new BizException(ErrorCode.REFUND_ALREADY_EXISTS);
        }
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, orderNo)
                .eq(Order::getStatus, order.getStatus())
                .set(Order::getStatus, OrderStatus.REFUNDING.getCode()));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }

        RefundRecord record = new RefundRecord();
        record.setTenantId(order.getTenantId() == null ? TenantContext.getTenantId() : order.getTenantId());
        record.setOrderNo(orderNo);
        record.setRefundNo(nextRefundNo());
        record.setUserId(userId);
        record.setStallId(order.getStallId());
        record.setAmount(order.getPayAmount());
        record.setReason(StringUtils.hasText(reason) ? reason : "用户申请退款");
        record.setStatus(RefundStatus.PENDING.getCode());
        record.setFromStatus(order.getStatus());
        record.setChannel("MOCK");
        record.setApplyTime(LocalDateTime.now());
        refundRecordMapper.insert(record);

        orderTxService.insertLog(orderNo, order.getStatus(), OrderStatus.REFUNDING.getCode(),
                "USER", "用户申请退款");
        return fill(record);
    }

    public PageResult<RefundRecord> userPage(Long userId, PageQuery query, Integer status) {
        Page<RefundRecord> page = refundRecordMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<RefundRecord>lambdaQuery()
                        .eq(RefundRecord::getUserId, userId)
                        .eq(status != null, RefundRecord::getStatus, status)
                        .orderByDesc(RefundRecord::getId));
        return PageResult.of(page.getRecords().stream().map(this::fill).toList(),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<RefundRecord> merchantPage(Long userId, PageQuery query, Integer status) {
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        Page<RefundRecord> page = refundRecordMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<RefundRecord>lambdaQuery()
                        .eq(RefundRecord::getStallId, stall.getId())
                        .eq(status != null, RefundRecord::getStatus, status)
                        .orderByDesc(RefundRecord::getId));
        return PageResult.of(page.getRecords().stream().map(this::fill).toList(),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<RefundRecord> adminPage(PageQuery query, Integer status, Long stallId) {
        Page<RefundRecord> page = refundRecordMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<RefundRecord>lambdaQuery()
                        .eq(status != null, RefundRecord::getStatus, status)
                        .eq(stallId != null, RefundRecord::getStallId, stallId)
                        .orderByDesc(RefundRecord::getId));
        return PageResult.of(page.getRecords().stream().map(this::fill).toList(),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    public Long stallIdOf(Long userId) {
        return FeignResults.require(stallClient.getStallByOwner(userId)).getId();
    }

    public List<RefundRecord> latestByUser(Long userId, int limit) {
        return refundRecordMapper.selectList(Wrappers.<RefundRecord>lambdaQuery()
                        .eq(RefundRecord::getUserId, userId)
                        .orderByDesc(RefundRecord::getId)
                        .last("LIMIT " + Math.min(Math.max(limit, 1), 50)))
                .stream().map(this::fill).toList();
    }

    /**
     * 商户审核通过；操作人必须是订单所属摊位的摊主。
     */
    @GlobalTransactional(name = "refund-approve-merchant", rollbackFor = Exception.class)
    @Transactional(rollbackFor = Exception.class)
    public RefundRecord approveByMerchant(Long userId, Long id, String remark) {
        RefundRecord record = requireRecord(id);
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        if (!stall.getId().equals(record.getStallId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权处理该退款单");
        }
        return approveInternal(record, "MERCHANT:" + userId, remark);
    }

    @Transactional(rollbackFor = Exception.class)
    public RefundRecord rejectByMerchant(Long userId, Long id, String remark) {
        RefundRecord record = requireRecord(id);
        StallDTO stall = FeignResults.require(stallClient.getStallByOwner(userId));
        if (!stall.getId().equals(record.getStallId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权处理该退款单");
        }
        return rejectInternal(record, "MERCHANT:" + userId, remark);
    }

    @GlobalTransactional(name = "refund-approve-admin", rollbackFor = Exception.class)
    @Transactional(rollbackFor = Exception.class)
    public RefundRecord approveByAdmin(Long id, String remark) {
        return approveInternal(requireRecord(id), "ADMIN", remark);
    }

    @Transactional(rollbackFor = Exception.class)
    public RefundRecord rejectByAdmin(Long id, String remark) {
        return rejectInternal(requireRecord(id), "ADMIN", remark);
    }

    @Transactional(rollbackFor = Exception.class)
    public RefundRecord cancel(Long userId, Long id) {
        RefundRecord record = requireRecord(id);
        if (!record.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权撤销该退款单");
        }
        if (record.getStatus() == null || record.getStatus() != RefundStatus.PENDING.getCode()) {
            throw new BizException(ErrorCode.REFUND_STATUS_INVALID);
        }
        Order order = requireOrder(record.getOrderNo());
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, order.getOrderNo())
                .eq(Order::getStatus, OrderStatus.REFUNDING.getCode())
                .set(Order::getStatus, record.getFromStatus()));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        record.setStatus(RefundStatus.REJECTED.getCode());
        record.setAuditRemark("用户撤销");
        record.setAuditTime(LocalDateTime.now());
        refundRecordMapper.updateById(record);
        orderTxService.insertLog(order.getOrderNo(), OrderStatus.REFUNDING.getCode(),
                record.getFromStatus(), "USER", "用户撤销退款申请");
        return fill(record);
    }

    private RefundRecord approveInternal(RefundRecord record, String operator, String remark) {
        if (record.getStatus() == null || record.getStatus() != RefundStatus.PENDING.getCode()) {
            throw new BizException(ErrorCode.REFUND_STATUS_INVALID);
        }
        Order order = requireOrder(record.getOrderNo());
        if (order.getStatus() == null || order.getStatus() != OrderStatus.REFUNDING.getCode()) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }

        record.setStatus(RefundStatus.REFUNDING.getCode());
        record.setAuditRemark(StringUtils.hasText(remark) ? remark : "审核通过，退款中");
        record.setAuditTime(LocalDateTime.now());
        record.setOperator(operator);
        refundRecordMapper.updateById(record);

        // 模拟渠道退款：支付单标记已退款，订单已退款，资金流水出账
        PaymentRecord payment = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderNo, order.getOrderNo())
                .eq(PaymentRecord::getStatus, 1)
                .orderByDesc(PaymentRecord::getId)
                .last("LIMIT 1"));
        if (payment != null) {
            payment.setStatus(3);
            paymentRecordMapper.updateById(payment);
        }
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, order.getOrderNo())
                .eq(Order::getStatus, OrderStatus.REFUNDING.getCode())
                .set(Order::getStatus, OrderStatus.REFUNDED.getCode())
                .set(Order::getRefundTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        if (order.getSlotId() != null) {
            stockService.restore(order.getSlotId(), order.getUserId(), 1);
            slotMapper.decreaseSold(order.getSlotId());
        }
        releaseCoupon(order);
        fundFlowService.recordRefund(order, record);

        record.setStatus(RefundStatus.REFUNDED.getCode());
        record.setRefundTime(LocalDateTime.now());
        record.setAuditRemark(StringUtils.hasText(remark) ? remark : "退款成功");
        refundRecordMapper.updateById(record);
        orderTxService.insertLog(order.getOrderNo(), OrderStatus.REFUNDING.getCode(),
                OrderStatus.REFUNDED.getCode(), "SYSTEM", "模拟渠道退款成功");
        return fill(record);
    }

    private RefundRecord rejectInternal(RefundRecord record, String operator, String remark) {
        if (record.getStatus() == null || record.getStatus() != RefundStatus.PENDING.getCode()) {
            throw new BizException(ErrorCode.REFUND_STATUS_INVALID);
        }
        Order order = requireOrder(record.getOrderNo());
        int rows = orderMapper.update(null, Wrappers.<Order>lambdaUpdate()
                .eq(Order::getOrderNo, order.getOrderNo())
                .eq(Order::getStatus, OrderStatus.REFUNDING.getCode())
                .set(Order::getStatus, record.getFromStatus()));
        if (rows == 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID);
        }
        record.setStatus(RefundStatus.REJECTED.getCode());
        record.setAuditRemark(StringUtils.hasText(remark) ? remark : "退款申请被驳回");
        record.setAuditTime(LocalDateTime.now());
        record.setOperator(operator);
        refundRecordMapper.updateById(record);
        orderTxService.insertLog(order.getOrderNo(), OrderStatus.REFUNDING.getCode(),
                record.getFromStatus(), operator, "退款申请驳回");
        return fill(record);
    }

    private void releaseCoupon(Order order) {
        if (order.getUserCouponId() == null) {
            return;
        }
        try {
            couponClient.release(order.getUserCouponId(), order.getOrderNo());
        } catch (Exception e) {
            log.warn("退款释放优惠券失败 orderNo={}", order.getOrderNo(), e);
        }
    }

    private boolean refundable(Integer status) {
        if (status == null) {
            return false;
        }
        return status == OrderStatus.PAID.getCode()
                || status == OrderStatus.ACCEPTED.getCode()
                || status == OrderStatus.MAKING.getCode()
                || status == OrderStatus.READY.getCode();
    }

    private RefundRecord requireRecord(Long id) {
        RefundRecord record = refundRecordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "退款单不存在");
        }
        return record;
    }

    private Order requireOrder(String orderNo) {
        Order order = orderMapper.selectByOrderNoGlobal(orderNo);
        if (order == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "订单不存在");
        }
        if (order.getTenantId() != null) {
            TenantContext.set(order.getTenantId());
        }
        return order;
    }

    private RefundRecord fill(RefundRecord record) {
        record.setStatusText(RefundStatus.labelOf(record.getStatus()));
        return record;
    }

    private String nextRefundNo() {
        return "RF" + System.currentTimeMillis()
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }
}