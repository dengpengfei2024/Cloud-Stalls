package com.cloudstalls.trade.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudstalls.api.dto.RevenuePointDTO;
import com.cloudstalls.trade.dto.ProductRankDTO;
import com.cloudstalls.trade.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * 支付回调 / 超时消费者没有用户上下文，按全局唯一的 order_no 定位订单，
     * 拿到 tenantId 后由业务层回填 TenantContext。
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM t_order WHERE order_no = #{orderNo} AND deleted = 0 LIMIT 1")
    Order selectByOrderNoGlobal(@Param("orderNo") String orderNo);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM t_order WHERE deleted = 0 AND status = 0 AND create_time < #{before} "
            + "ORDER BY id LIMIT #{limit}")
    List<Order> selectTimeoutCandidates(@Param("before") LocalDateTime before,
                                        @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM t_order WHERE deleted = 0 AND DATE(create_time) = #{date} "
            + "AND (#{marketId} IS NULL OR market_id = #{marketId})")
    long countByDate(@Param("date") String date, @Param("marketId") Long marketId);

    @Select("SELECT COUNT(*) FROM t_order WHERE deleted = 0 AND status BETWEEN 1 AND 5 "
            + "AND DATE(create_time) = #{date} AND (#{marketId} IS NULL OR market_id = #{marketId})")
    long countPaidByDate(@Param("date") String date, @Param("marketId") Long marketId);

    @Select("SELECT COUNT(*) FROM t_order WHERE deleted = 0 AND status = 6 "
            + "AND DATE(create_time) = #{date} AND (#{marketId} IS NULL OR market_id = #{marketId})")
    long countCanceledByDate(@Param("date") String date, @Param("marketId") Long marketId);

    @Select("SELECT COALESCE(SUM(pay_amount), 0) FROM t_order WHERE deleted = 0 AND status BETWEEN 1 AND 5 "
            + "AND DATE(create_time) = #{date} AND (#{marketId} IS NULL OR market_id = #{marketId})")
    BigDecimal sumPaidAmount(@Param("date") String date, @Param("marketId") Long marketId);

    /**
     * 未支付订单也占着产能：Redis 丢失后重建库存时必须一起扣掉，否则会超卖
     */
    @Select("SELECT COUNT(*) FROM t_order WHERE deleted = 0 AND slot_id = #{slotId} AND status = 0")
    long countUnpaidBySlot(@Param("slotId") Long slotId);

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS date, "
            + "COALESCE(SUM(pay_amount), 0) AS amount, COUNT(*) AS orderCount "
            + "FROM t_order WHERE deleted = 0 AND status BETWEEN 1 AND 5 "
            + "AND create_time >= #{start} AND (#{marketId} IS NULL OR market_id = #{marketId}) "
            + "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') "
            + "ORDER BY DATE_FORMAT(create_time, '%Y-%m-%d')")
    List<RevenuePointDTO> revenueTrend(@Param("start") LocalDateTime start, @Param("marketId") Long marketId);

    @Select("SELECT oi.product_id AS productId, oi.product_name AS productName, "
            + "SUM(oi.quantity) AS quantity, SUM(oi.amount) AS amount "
            + "FROM t_order_item oi JOIN t_order o ON o.id = oi.order_id "
            + "WHERE o.deleted = 0 AND o.status BETWEEN 1 AND 5 AND o.stall_id = #{stallId} "
            + "AND o.create_time >= #{start} GROUP BY oi.product_id, oi.product_name "
            + "ORDER BY quantity DESC LIMIT 10")
    List<ProductRankDTO> productRank(@Param("stallId") Long stallId, @Param("start") LocalDateTime start);

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS date, "
            + "COALESCE(SUM(pay_amount), 0) AS amount, COUNT(*) AS orderCount "
            + "FROM t_order WHERE deleted = 0 AND status BETWEEN 1 AND 5 "
            + "AND stall_id = #{stallId} AND create_time >= #{start} "
            + "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') "
            + "ORDER BY DATE_FORMAT(create_time, '%Y-%m-%d')")
    List<RevenuePointDTO> merchantRevenueTrend(@Param("stallId") Long stallId,
                                               @Param("start") LocalDateTime start);
}