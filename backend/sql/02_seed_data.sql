-- ============================================================
-- 云上小摊 CloudStalls · 测试种子数据（小规模夜市）
-- 规模：2 个市集、11 个摊位、22 个商品、34 个时段、6 笔订单
-- 说明：日期使用 CURDATE()/NOW()，保证每天导入都是"今天"的数据
-- ============================================================
USE cloud_stalls;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 租户与账号
-- ------------------------------------------------------------
INSERT INTO t_tenant (id, name, contact, phone, status) VALUES
(1, '星港夜市运营管理有限公司', '王经理', '13800000001', 1),
(2, '老码头文创运营有限公司', '李经理', '13800000002', 1);

-- 1 平台超管；2/3 运营方管理员；11~19 星港摊主；20 老码头摊主；21~23 消费者
INSERT INTO t_user (id, tenant_id, phone, nickname, avatar, user_type, status) VALUES
(1, NULL, '13800000001', '平台超管', NULL, 1, 1),
(2, 1, '13800000002', '星港管理员', NULL, 2, 1),
(3, 2, '13800000003', '老码头管理员', NULL, 2, 1),
(11, 1, '13800000011', '老张烧烤', NULL, 3, 1),
(12, 1, '13800000012', '阿香卤味', NULL, 3, 1),
(13, 1, '13800000013', '铁板鱿鱼', NULL, 3, 1),
(14, 1, '13800000014', '长沙臭豆腐', NULL, 3, 1),
(15, 1, '13800000015', '柠檬茶铺', NULL, 3, 1),
(16, 1, '13800000016', '手打冰粉', NULL, 3, 1),
(17, 1, '13800000017', '椰子冻', NULL, 3, 1),
(18, 1, '13800000018', '手作银饰', NULL, 3, 1),
(19, 1, '13800000019', '原创插画', NULL, 3, 1),
(20, 2, '13800000020', '老码头香薰', NULL, 3, 1),
(24, 2, '13800000024', '码头饭团', NULL, 3, 1),
(26, 1, '13800000026', '小陈糖画', NULL, 3, 1),
(21, 1, '13800000021', '小陈', NULL, 4, 1),
(22, 1, '13800000022', '阿俊', NULL, 4, 1),
(23, 1, '13800000023', '露露', NULL, 4, 1);

-- ------------------------------------------------------------
-- 市集 / 区域 / 摊位
-- ------------------------------------------------------------
INSERT INTO t_market (id, tenant_id, name, address, open_time, close_time, cover, intro, status) VALUES
(1, 1, '星港夜市（滨江广场）', '滨江大道 88 号', '17:00:00', '23:00:00',
 'https://img.example.com/market/xinggang.jpg', '江边夜市，小吃、冰饮与手作摊位聚集地', 1),
(2, 2, '老码头文创市集', '老码头 3 号仓库', '10:00:00', '20:00:00',
 'https://img.example.com/market/laomatou.jpg', '周末文创市集，主打手作与轻食', 1);

INSERT INTO t_zone (id, market_id, name, sort, deleted) VALUES
(1, 1, 'A区·烟火小吃', 1, 0),
(2, 1, 'B区·冰饮甜水', 2, 0),
(3, 1, 'C区·手作文创', 3, 0),
(4, 2, 'D区·文创摊位', 1, 0),
(5, 2, 'E区·轻食', 2, 0);

INSERT INTO t_stall (id, tenant_id, market_id, zone_id, owner_user_id, code, name, category, cover,
                     images, intro, status, credit_score, subscription_type, subscription_expire) VALUES
(1, 1, 1, 1, 11, 'A01', '老张烧烤', '美食', 'https://img.example.com/stall/a01.jpg',
 '["https://img.example.com/stall/a01-1.jpg"]', '炭火现烤，羊肉串是招牌', 1, 109, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(2, 1, 1, 1, 12, 'A02', '阿香卤味', '美食', 'https://img.example.com/stall/a02.jpg',
 '["https://img.example.com/stall/a02-1.jpg"]', '老卤慢炖，卤鸡爪每天限量', 1, 103, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(3, 1, 1, 1, 13, 'A03', '铁板鱿鱼', '美食', 'https://img.example.com/stall/a03.jpg',
 NULL, '铁板现压，鱿鱼须加辣更香', 1, 91, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(4, 1, 1, 1, 14, 'A04', '长沙臭豆腐', '美食', 'https://img.example.com/stall/a04.jpg',
 NULL, '外酥里嫩，配自制剁椒', 1, 100, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(5, 1, 1, 2, 15, 'B01', '柠檬茶铺', '饮品', 'https://img.example.com/stall/b01.jpg',
 '["https://img.example.com/stall/b01-1.jpg"]', '手打柠檬茶，冰量可调', 1, 114, 2, DATE_ADD(NOW(), INTERVAL 80 DAY)),
(6, 1, 1, 2, 16, 'B02', '手打冰粉', '饮品', 'https://img.example.com/stall/b02.jpg',
 NULL, '红糖冰粉配十种小料', 1, 99, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(7, 1, 1, 2, 17, 'B03', '椰子冻', '饮品', 'https://img.example.com/stall/b03.jpg',
 NULL, '现开椰青，椰香浓郁', 1, 105, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(8, 1, 1, 3, 18, 'C01', '手作银饰', '文创', 'https://img.example.com/stall/c01.jpg',
 '["https://img.example.com/stall/c01-1.jpg"]', '现场刻字，可定制戒指', 1, 115, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(9, 1, 1, 3, 19, 'C02', '原创插画', '文创', 'https://img.example.com/stall/c02.jpg',
 NULL, '城市主题明信片与帆布袋', 1, 110, 2, DATE_ADD(NOW(), INTERVAL 60 DAY)),
(10, 2, 2, 4, 20, 'D01', '老码头香薰', '文创', 'https://img.example.com/stall/d01.jpg',
 NULL, '手工大豆蜡香薰', 1, 100, 1, NULL),
(11, 2, 2, 5, 24, 'E01', '码头饭团', '轻食', 'https://img.example.com/stall/e01.jpg',
 NULL, '现捏饭团，适合逛市集垫肚子', 1, 100, 2, DATE_ADD(NOW(), INTERVAL 30 DAY));

-- 证照：餐饮摊位执照 + 食品经营许可，文创摊位仅营业执照
INSERT INTO t_stall_certificate (tenant_id, stall_id, cert_type, cert_no, file_url, expire_date, status) VALUES
(1, 1, 'BUSINESS_LICENSE', 'BL-A01-2026', 'https://img.example.com/cert/a01-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 1, 'FOOD_PERMIT', 'FP-A01-2026', 'https://img.example.com/cert/a01-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 180 DAY), 1),
(1, 1, 'HEALTH_CERT', 'HC-A01-2026', 'https://img.example.com/cert/a01-hc.jpg', DATE_ADD(CURDATE(), INTERVAL 20 DAY), 2),
(1, 2, 'BUSINESS_LICENSE', 'BL-A02-2026', 'https://img.example.com/cert/a02-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 2, 'FOOD_PERMIT', 'FP-A02-2026', 'https://img.example.com/cert/a02-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 200 DAY), 1),
(1, 3, 'BUSINESS_LICENSE', 'BL-A03-2026', 'https://img.example.com/cert/a03-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 3, 'FOOD_PERMIT', 'FP-A03-2026', 'https://img.example.com/cert/a03-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 90 DAY), 1),
(1, 4, 'BUSINESS_LICENSE', 'BL-A04-2026', 'https://img.example.com/cert/a04-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 4, 'FOOD_PERMIT', 'FP-A04-2026', 'https://img.example.com/cert/a04-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 60 DAY), 1),
(1, 5, 'BUSINESS_LICENSE', 'BL-B01-2026', 'https://img.example.com/cert/b01-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 5, 'FOOD_PERMIT', 'FP-B01-2026', 'https://img.example.com/cert/b01-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 150 DAY), 1),
(1, 5, 'HEALTH_CERT', 'HC-B01-2026', 'https://img.example.com/cert/b01-hc.jpg', DATE_ADD(CURDATE(), INTERVAL 300 DAY), 1),
(1, 6, 'BUSINESS_LICENSE', 'BL-B02-2026', 'https://img.example.com/cert/b02-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 6, 'FOOD_PERMIT', 'FP-B02-2026', 'https://img.example.com/cert/b02-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 120 DAY), 1),
(1, 7, 'BUSINESS_LICENSE', 'BL-B03-2026', 'https://img.example.com/cert/b03-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 7, 'FOOD_PERMIT', 'FP-B03-2026', 'https://img.example.com/cert/b03-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 75 DAY), 1),
(1, 8, 'BUSINESS_LICENSE', 'BL-C01-2026', 'https://img.example.com/cert/c01-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(1, 9, 'BUSINESS_LICENSE', 'BL-C02-2026', 'https://img.example.com/cert/c02-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(2, 10, 'BUSINESS_LICENSE', 'BL-D01-2026', 'https://img.example.com/cert/d01-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(2, 11, 'BUSINESS_LICENSE', 'BL-E01-2026', 'https://img.example.com/cert/e01-bl.jpg', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 1),
(2, 11, 'FOOD_PERMIT', 'FP-E01-2026', 'https://img.example.com/cert/e01-fp.jpg', DATE_ADD(CURDATE(), INTERVAL 100 DAY), 1);

-- 入驻审核：一条待审、一条已通过
INSERT INTO t_stall_audit (tenant_id, market_id, apply_user_id, stall_name, category, contact_phone, material,
                           status, remark, audit_time) VALUES
(1, 1, 26, '小陈糖画', '文创', '13800000026', '{"images":["https://img.example.com/apply/tanghua.jpg"]}', 0, NULL, NULL),
(1, 1, 21, '阿俊烤肠', '美食', '13800000021', '{"images":["https://img.example.com/apply/kaochang.jpg"]}', 1, '材料齐全，通过', DATE_SUB(NOW(), INTERVAL 20 DAY));

-- 套餐订阅
INSERT INTO t_stall_subscription (tenant_id, stall_id, package_type, start_time, end_time, amount, status) VALUES
(1, 1, 2, DATE_SUB(NOW(), INTERVAL 30 DAY), DATE_ADD(NOW(), INTERVAL 60 DAY), 299.00, 1),
(1, 5, 2, DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_ADD(NOW(), INTERVAL 80 DAY), 598.00, 1),
(1, 8, 1, DATE_SUB(NOW(), INTERVAL 100 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY), 0.00, 0);

-- ------------------------------------------------------------
-- 类目与商品
-- ------------------------------------------------------------
INSERT INTO t_category (id, tenant_id, name, sort, status) VALUES
(1, 1, '烧烤', 1, 1),
(2, 1, '卤味', 2, 1),
(3, 1, '小吃', 3, 1),
(4, 1, '饮品', 4, 1),
(5, 1, '文创', 5, 1),
(6, 1, '轻食', 6, 1),
(7, 2, '文创', 1, 1),
(8, 2, '轻食', 2, 1);

INSERT INTO t_product (id, tenant_id, stall_id, category_id, name, cover, images, price, origin_price, unit,
                      intro, daily_limit, sort, status) VALUES
(1, 1, 1, 1, '炭烤羊肉串', 'https://img.example.com/p/1.jpg', NULL, 3.50, 4.00, '串', '现串现烤，孜然味足', 300, 1, 1),
(2, 1, 1, 1, '烤鸡翅', 'https://img.example.com/p/2.jpg', NULL, 6.00, NULL, '个', '蜜汁/香辣可选', 100, 2, 1),
(3, 1, 1, 1, '蒜蓉烤茄子', 'https://img.example.com/p/3.jpg', NULL, 12.00, NULL, '份', '整只茄子铺满蒜蓉', 30, 3, 1),
(4, 1, 2, 2, '卤鸡爪', 'https://img.example.com/p/4.jpg', NULL, 5.00, NULL, '个', '老卤入味，软糯脱骨', 100, 1, 1),
(5, 1, 2, 2, '卤藕片', 'https://img.example.com/p/5.jpg', NULL, 4.00, NULL, '份', '脆爽微辣', 80, 2, 1),
(6, 1, 3, 3, '铁板鱿鱼', 'https://img.example.com/p/6.jpg', NULL, 15.00, 18.00, '份', '整只鱿鱼现压', 60, 1, 1),
(7, 1, 3, 3, '铁板豆腐', 'https://img.example.com/p/7.jpg', NULL, 10.00, NULL, '份', '外焦里嫩', 50, 2, 1),
(8, 1, 4, 3, '长沙臭豆腐', 'https://img.example.com/p/8.jpg', NULL, 12.00, NULL, '份', '黑色经典，配剁椒汁', 80, 1, 1),
(9, 1, 4, 3, '炸串拼盘', 'https://img.example.com/p/9.jpg', NULL, 18.00, NULL, '份', '荤素搭配 8 串', 40, 2, 1),
(10, 1, 5, 4, '手打柠檬茶', 'https://img.example.com/p/10.jpg', NULL, 12.00, 15.00, '杯', '香水柠檬现捶', 200, 1, 1),
(11, 1, 5, 4, '鸭屎香柠檬茶', 'https://img.example.com/p/11.jpg', NULL, 15.00, NULL, '杯', '茶香更浓', 150, 2, 1),
(12, 1, 6, 4, '红糖冰粉', 'https://img.example.com/p/12.jpg', NULL, 8.00, NULL, '碗', '手搓冰粉，十种小料', 120, 1, 1),
(13, 1, 6, 4, '水果冰粉', 'https://img.example.com/p/13.jpg', NULL, 12.00, NULL, '碗', '当季水果', 80, 2, 1),
(14, 1, 7, 4, '原味椰子冻', 'https://img.example.com/p/14.jpg', NULL, 16.00, NULL, '份', '现开椰青制作', 60, 1, 1),
(15, 1, 7, 4, '芒果椰子冻', 'https://img.example.com/p/15.jpg', NULL, 18.00, NULL, '份', '加芒果果肉', 40, 2, 1),
(16, 1, 8, 5, '手作银戒指', 'https://img.example.com/p/16.jpg', NULL, 88.00, 108.00, '枚', '可现场刻字', 20, 1, 1),
(17, 1, 8, 5, '银手链', 'https://img.example.com/p/17.jpg', NULL, 128.00, NULL, '条', '手工编织', 10, 2, 1),
(18, 1, 9, 5, '原创明信片', 'https://img.example.com/p/18.jpg', NULL, 9.90, NULL, '张', '城市夜景系列', 100, 1, 1),
(19, 1, 9, 5, '插画帆布袋', 'https://img.example.com/p/19.jpg', NULL, 39.00, NULL, '个', '厚帆布，可装 A4', 30, 2, 1),
(20, 2, 10, 7, '手作香薰', 'https://img.example.com/p/20.jpg', NULL, 45.00, NULL, '个', '大豆蜡，三种香型', 50, 1, 1),
(21, 2, 11, 8, '码头饭团', 'https://img.example.com/p/21.jpg', NULL, 12.00, NULL, '个', '现捏，海苔脆', 100, 1, 1),
(22, 2, 11, 8, '手打柠檬水', 'https://img.example.com/p/22.jpg', NULL, 8.00, NULL, '杯', '清爽解腻', 100, 2, 1);

-- ------------------------------------------------------------
-- 时段产能（今天 + 明天）
-- ------------------------------------------------------------
INSERT INTO t_stall_slot (id, stall_id, slot_date, start_time, end_time, capacity, sold, status) VALUES
(1, 1, CURDATE(), '17:00:00', '19:00:00', 20, 3, 1),
(2, 1, CURDATE(), '19:00:00', '21:00:00', 20, 5, 1),
(3, 2, CURDATE(), '17:00:00', '19:00:00', 15, 2, 1),
(4, 2, CURDATE(), '19:00:00', '21:00:00', 15, 1, 1),
(5, 3, CURDATE(), '17:00:00', '19:00:00', 20, 4, 1),
(6, 3, CURDATE(), '19:00:00', '21:00:00', 20, 2, 1),
(7, 4, CURDATE(), '17:00:00', '19:00:00', 20, 1, 1),
(8, 4, CURDATE(), '19:00:00', '21:00:00', 20, 0, 1),
(9, 5, CURDATE(), '17:00:00', '19:00:00', 30, 6, 1),
(10, 5, CURDATE(), '19:00:00', '21:00:00', 30, 8, 1),
(11, 6, CURDATE(), '17:00:00', '19:00:00', 20, 2, 1),
(12, 6, CURDATE(), '19:00:00', '21:00:00', 20, 1, 1),
(13, 7, CURDATE(), '17:00:00', '19:00:00', 15, 1, 1),
(14, 7, CURDATE(), '19:00:00', '21:00:00', 15, 2, 1),
(15, 8, CURDATE(), '18:00:00', '21:00:00', 10, 1, 1),
(16, 9, CURDATE(), '18:00:00', '21:00:00', 10, 1, 1),
(17, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '17:00:00', '19:00:00', 20, 0, 1),
(18, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 20, 0, 1),
(19, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '17:00:00', '19:00:00', 15, 0, 1),
(20, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 15, 0, 1),
(21, 3, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '17:00:00', '19:00:00', 20, 0, 1),
(22, 3, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 20, 0, 1),
(23, 4, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '17:00:00', '19:00:00', 20, 0, 1),
(24, 4, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 20, 0, 1),
(25, 5, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '17:00:00', '19:00:00', 30, 0, 1),
(26, 5, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 30, 0, 1),
(27, 6, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '17:00:00', '19:00:00', 20, 0, 1),
(28, 6, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 20, 0, 1),
(29, 7, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '17:00:00', '19:00:00', 15, 0, 1),
(30, 7, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '19:00:00', '21:00:00', 15, 0, 1),
(31, 8, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '18:00:00', '21:00:00', 10, 0, 1),
(32, 9, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '18:00:00', '21:00:00', 10, 0, 1),
(33, 10, CURDATE(), '18:00:00', '20:00:00', 10, 0, 1),
(34, 11, CURDATE(), '12:00:00', '14:00:00', 10, 0, 1);

-- ------------------------------------------------------------
-- 优惠券
-- ------------------------------------------------------------
INSERT INTO t_coupon (id, tenant_id, stall_id, name, type, threshold_amount, discount_amount, discount_rate,
                      total, remain, per_user_limit, valid_start, valid_end, status) VALUES
(1, 1, 5, '柠檬茶满20减5', 1, 20.00, 5.00, NULL, 100, 93, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 7 DAY), 1),
(2, 1, 1, '烧烤满30减8', 1, 30.00, 8.00, NULL, 50, 48, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 7 DAY), 1),
(3, 1, 1, '烧烤 85 折', 2, 0.00, NULL, 0.85, 30, 29, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 7 DAY), 1),
(4, 1, 8, '银饰满100减15', 1, 100.00, 15.00, NULL, 20, 20, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 7 DAY), 1);

INSERT INTO t_user_coupon (id, user_id, coupon_id, status, order_no, receive_time, use_time, expire_time) VALUES
(1, 21, 1, 0, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, DATE_ADD(NOW(), INTERVAL 7 DAY)),
(2, 21, 3, 1, 'CS20261116000001', DATE_SUB(NOW(), INTERVAL 1 DAY), TIMESTAMP(CURDATE(), '18:00:00'), DATE_ADD(NOW(), INTERVAL 7 DAY)),
(3, 22, 2, 0, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_ADD(NOW(), INTERVAL 7 DAY)),
(4, 23, 4, 0, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_ADD(NOW(), INTERVAL 7 DAY)),
(5, 22, 1, 0, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_ADD(NOW(), INTERVAL 7 DAY)),
(6, 23, 2, 0, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_ADD(NOW(), INTERVAL 7 DAY));

-- ------------------------------------------------------------
-- 订单与支付
-- ------------------------------------------------------------
INSERT INTO t_order (id, order_no, tenant_id, user_id, market_id, stall_id, slot_id, pickup_no,
                     total_amount, discount_amount, pay_amount, user_coupon_id, status, pay_channel,
                     pay_time, finish_time, cancel_time, cancel_reason, remark, idempotency_key, create_time) VALUES
(1, 'CS20261116000001', 1, 21, 1, 1, 1, 1, 19.00, 2.85, 16.15, 2, 5, 'MOCK',
 TIMESTAMP(CURDATE(), '18:05:00'), TIMESTAMP(CURDATE(), '18:35:00'), NULL, NULL, '少辣', 'seed-order-1', TIMESTAMP(CURDATE(), '18:00:00')),
(2, 'CS20261116000002', 1, 22, 1, 5, 9, 2, 27.00, 0.00, 27.00, NULL, 4, 'MOCK',
 TIMESTAMP(CURDATE(), '18:20:00'), NULL, NULL, NULL, '两杯去冰', 'seed-order-2', TIMESTAMP(CURDATE(), '18:15:00')),
(3, 'CS20261116000003', 1, 23, 1, 2, 3, NULL, 9.00, 0.00, 9.00, NULL, 2, 'MOCK',
 TIMESTAMP(CURDATE(), '19:05:00'), NULL, NULL, NULL, NULL, 'seed-order-3', TIMESTAMP(CURDATE(), '19:00:00')),
(4, 'CS20261116000004', 1, 21, 1, 8, 15, NULL, 88.00, 0.00, 88.00, NULL, 1, 'MOCK',
 TIMESTAMP(CURDATE(), '19:30:00'), NULL, NULL, NULL, '刻字：平安', 'seed-order-4', TIMESTAMP(CURDATE(), '19:25:00')),
(5, 'CS20261116000005', 1, 22, 1, 3, 5, NULL, 15.00, 0.00, 15.00, NULL, 0, NULL,
 NULL, NULL, NULL, NULL, NULL, 'seed-order-5', TIMESTAMP(CURDATE(), '19:40:00')),
(6, 'CS20261116000006', 1, 23, 1, 4, 7, NULL, 12.00, 0.00, 12.00, NULL, 6, NULL,
 NULL, NULL, TIMESTAMP(CURDATE(), '17:30:00'), '超时未支付', NULL, 'seed-order-6', TIMESTAMP(CURDATE(), '17:00:00'));

INSERT INTO t_order_item (order_id, product_id, product_name, product_cover, price, quantity, amount, snapshot) VALUES
(1, 1, '炭烤羊肉串', 'https://img.example.com/p/1.jpg', 3.50, 2, 7.00, NULL),
(1, 2, '烤鸡翅', 'https://img.example.com/p/2.jpg', 6.00, 2, 12.00, NULL),
(2, 10, '手打柠檬茶', 'https://img.example.com/p/10.jpg', 12.00, 1, 12.00, NULL),
(2, 11, '鸭屎香柠檬茶', 'https://img.example.com/p/11.jpg', 15.00, 1, 15.00, NULL),
(3, 4, '卤鸡爪', 'https://img.example.com/p/4.jpg', 5.00, 1, 5.00, NULL),
(3, 5, '卤藕片', 'https://img.example.com/p/5.jpg', 4.00, 1, 4.00, NULL),
(4, 16, '手作银戒指', 'https://img.example.com/p/16.jpg', 88.00, 1, 88.00, NULL),
(5, 6, '铁板鱿鱼', 'https://img.example.com/p/6.jpg', 15.00, 1, 15.00, NULL),
(6, 8, '长沙臭豆腐', 'https://img.example.com/p/8.jpg', 12.00, 1, 12.00, NULL);

INSERT INTO t_payment_record (order_no, channel, trade_no, amount, status, callback_time, raw) VALUES
('CS20261116000001', 'MOCK', 'MOCK202611160001', 16.15, 1, TIMESTAMP(CURDATE(), '18:05:00'), '{"mock":true}'),
('CS20261116000002', 'MOCK', 'MOCK202611160002', 27.00, 1, TIMESTAMP(CURDATE(), '18:20:00'), '{"mock":true}'),
('CS20261116000003', 'MOCK', 'MOCK202611160003', 9.00, 1, TIMESTAMP(CURDATE(), '19:05:00'), '{"mock":true}'),
('CS20261116000004', 'MOCK', 'MOCK202611160004', 88.00, 1, TIMESTAMP(CURDATE(), '19:30:00'), '{"mock":true}');

INSERT INTO t_order_status_log (order_no, from_status, to_status, operator, remark, create_time) VALUES
('CS20261116000001', 0, 1, 'PAY', '支付成功', TIMESTAMP(CURDATE(), '18:05:00')),
('CS20261116000001', 1, 2, 'MERCHANT', '接单', TIMESTAMP(CURDATE(), '18:08:00')),
('CS20261116000001', 2, 3, 'MERCHANT', '开始制作', TIMESTAMP(CURDATE(), '18:10:00')),
('CS20261116000001', 3, 4, 'MERCHANT', '制作完成，取餐号 A001', TIMESTAMP(CURDATE(), '18:30:00')),
('CS20261116000001', 4, 5, 'MERCHANT', '订单完成', TIMESTAMP(CURDATE(), '18:35:00')),
('CS20261116000002', 0, 1, 'PAY', '支付成功', TIMESTAMP(CURDATE(), '18:20:00')),
('CS20261116000002', 1, 2, 'MERCHANT', '接单', TIMESTAMP(CURDATE(), '18:22:00')),
('CS20261116000002', 2, 3, 'MERCHANT', '开始制作', TIMESTAMP(CURDATE(), '18:25:00')),
('CS20261116000002', 3, 4, 'MERCHANT', '制作完成，取餐号 A002', TIMESTAMP(CURDATE(), '18:40:00')),
('CS20261116000003', 0, 1, 'PAY', '支付成功', TIMESTAMP(CURDATE(), '19:05:00')),
('CS20261116000003', 1, 2, 'MERCHANT', '接单', TIMESTAMP(CURDATE(), '19:06:00')),
('CS20261116000004', 0, 1, 'PAY', '支付成功', TIMESTAMP(CURDATE(), '19:30:00')),
('CS20261116000006', 0, 6, 'SYSTEM', '超时未支付自动取消', TIMESTAMP(CURDATE(), '17:30:00'));

-- ------------------------------------------------------------
-- 出摊与信用
-- ------------------------------------------------------------
INSERT INTO t_stall_attendance (tenant_id, market_id, stall_id, work_date, check_in_time, status, source) VALUES
(1, 1, 1, CURDATE(), TIMESTAMP(CURDATE(), '16:50:00'), 1, 1),
(1, 1, 2, CURDATE(), TIMESTAMP(CURDATE(), '16:55:00'), 1, 1),
(1, 1, 3, CURDATE(), NULL, 2, 1),
(1, 1, 5, CURDATE(), TIMESTAMP(CURDATE(), '16:40:00'), 1, 1),
(1, 1, 6, CURDATE(), TIMESTAMP(CURDATE(), '16:45:00'), 1, 1),
(1, 1, 8, CURDATE(), TIMESTAMP(CURDATE(), '17:30:00'), 1, 1),
(1, 1, 9, CURDATE(), TIMESTAMP(CURDATE(), '17:35:00'), 1, 1);

INSERT INTO t_credit_rule (tenant_id, code, name, event_type, score_delta, enabled, remark) VALUES
(1, 'ATTENDANCE', '出摊打卡', 'ATTENDANCE', 1, 1, '按日打卡，月上限 +10'),
(1, 'ONTIME', '准时出餐', 'ONTIME', 2, 1, '准时率达标奖励'),
(1, 'COMPLAINT', '有效投诉', 'COMPLAINT', -5, 1, '核实后扣分'),
(1, 'INSPECTION_EXCELLENT', '抽检优秀', 'INSPECTION', 5, 1, '卫生/资质抽检优秀'),
(1, 'CERT_EXPIRED', '证照过期', 'INSPECTION', -10, 1, '证照过期未更新');

INSERT INTO t_credit_record (tenant_id, stall_id, rule_code, score_delta, score_after, biz_type, biz_id, remark, create_time) VALUES
(1, 1, 'ATTENDANCE', 1, 109, 'ATTENDANCE', 'seed-att-1', '出摊打卡', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1, 2, 'ATTENDANCE', 1, 103, 'ATTENDANCE', 'seed-att-2', '出摊打卡', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1, 3, 'COMPLAINT', -5, 91, 'COMPLAINT', 'seed-cmp-3', '排队超时投诉', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1, 5, 'ONTIME', 2, 114, 'ONTIME', 'seed-ontime-5', '准时出餐', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1, 8, 'INSPECTION_EXCELLENT', 5, 115, 'INSPECTION', 'seed-insp-8', '卫生抽检优秀', DATE_SUB(NOW(), INTERVAL 3 DAY));

-- ------------------------------------------------------------
-- 内容与活动
-- ------------------------------------------------------------
INSERT INTO t_post (id, tenant_id, user_id, market_id, stall_id, content, images, like_count, status, create_time) VALUES
(1, 1, 21, 1, 1, '老张烧烤的羊肉串真的绝，孜然给得足，配冰柠檬茶刚好。', '["https://img.example.com/post/1.jpg"]', 12, 1, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(2, 1, 22, 1, 5, '柠檬茶铺今天出了鸭屎香新品，茶味比常规款更浓。', '["https://img.example.com/post/2.jpg"]', 8, 1, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(3, 1, 23, 1, 8, '在手作银饰摊位刻了一个戒指，师傅现场打磨，半小时取。', '["https://img.example.com/post/3.jpg"]', 5, 1, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(4, 1, 21, 1, 9, '插画摊的夜景明信片很适合寄给朋友，9.9 一张。', '["https://img.example.com/post/4.jpg"]', 2, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 1, 22, 1, 6, '冰粉小料可以自己加，红糖味很正。', NULL, 0, 0, DATE_SUB(NOW(), INTERVAL 1 HOUR)),
(6, 1, 23, 1, 3, '低价代排队，需要的私聊。', NULL, 0, 2, DATE_SUB(NOW(), INTERVAL 2 DAY));

INSERT INTO t_post_like (post_id, user_id) VALUES
(1, 22), (1, 23), (2, 21), (2, 23), (3, 21), (4, 22);

INSERT INTO t_follow (user_id, stall_id) VALUES
(21, 1), (21, 5), (22, 5), (22, 8), (23, 1), (23, 6);

INSERT INTO t_activity (tenant_id, stall_id, market_id, title, content, start_time, end_time, status) VALUES
(1, 1, 1, '烧烤满 30 减 8', '本周五至周日，满 30 减 8，可与平台券叠加。', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 7 DAY), 1),
(1, 5, 1, '柠檬茶第二杯半价', '每晚 20:00 后，第二杯半价。', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 5 DAY), 1);

-- ------------------------------------------------------------
-- 运维 AIDBA
-- ------------------------------------------------------------
INSERT INTO t_ops_metric (metric_name, metric_value, tags, collect_time) VALUES
('jvm.heap.used.mb', 186.5000, NULL, DATE_SUB(NOW(), INTERVAL 2 MINUTE)),
('jvm.threads.live', 42.0000, NULL, DATE_SUB(NOW(), INTERVAL 2 MINUTE)),
('db.threads.connected', 8.0000, 'mysql', DATE_SUB(NOW(), INTERVAL 2 MINUTE)),
('db.slow.queries', 6.0000, 'mysql', DATE_SUB(NOW(), INTERVAL 2 MINUTE)),
('db.innodb.row.lock.waits', 3.0000, 'mysql', DATE_SUB(NOW(), INTERVAL 2 MINUTE)),
('db.questions', 128734.0000, 'mysql', DATE_SUB(NOW(), INTERVAL 2 MINUTE)),
('jvm.heap.used.mb', 191.2000, NULL, DATE_SUB(NOW(), INTERVAL 1 MINUTE)),
('db.slow.queries', 7.0000, 'mysql', DATE_SUB(NOW(), INTERVAL 1 MINUTE));

INSERT INTO t_ops_slow_sql (sql_text, db_name, execute_time, rows_examined, rows_sent, analyze_result, suggestion, create_time) VALUES
('SELECT * FROM t_order WHERE user_id = 21 ORDER BY create_time DESC LIMIT 20000, 20', 'cloud_stalls', 1860.5000, 520000, 20, NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 HOUR)),
('SELECT * FROM t_stall WHERE name LIKE ''%烧烤%''', 'cloud_stalls', 920.3000, 11, 2, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
('UPDATE t_stall_slot SET sold = sold + 1 WHERE id = 1', 'cloud_stalls', 120.4000, 1, 0, NULL, NULL, DATE_SUB(NOW(), INTERVAL 3 HOUR));

INSERT INTO t_ops_alert (alert_type, level, content, status, create_time) VALUES
('SLOW_SQL', 3, '慢 SQL 超过 2s：深分页查询订单列表', 0, DATE_SUB(NOW(), INTERVAL 50 MINUTE)),
('LOCK_WAIT', 2, '库存更新行锁等待偏高，请检查长事务', 0, DATE_SUB(NOW(), INTERVAL 30 MINUTE));

INSERT INTO t_ops_knowledge (title, content, tags) VALUES
('深分页如何优化', 'LIMIT 偏移过大时，MySQL 会扫描并丢弃前 N 行。建议改用游标分页：SELECT ... WHERE id < lastId ORDER BY id DESC LIMIT 20，或使用延迟关联先取主键再回表。', '慢SQL,深分页,索引'),
('慢 SQL 缺索引的典型特征', 'EXPLAIN 中 type=ALL 且 rows 很大、rows_examined 远大于 rows_sent 时，通常缺少合适的联合索引。联合索引遵循最左前缀原则，把等值条件放前面、范围条件放后面。', '慢SQL,索引,EXPLAIN'),
('库存对账差异怎么处理', '分时产能以 Redis 为准，DB 的 sold 只做兜底。每 5 分钟对比 capacity - sold 与 Redis 余量，出现差异先告警，不要自动覆盖；确认订单状态后再人工修复，避免把正常在途订单回滚掉。', '库存,对账,Redis'),
('RabbitMQ 消息重复消费', '消费端用 t_mq_consume_log 的 (msg_id, consumer) 唯一键做幂等；业务处理失败时 nack 且不重新入队，让消息进入死信队列，由补偿任务处理，避免毒消息打满队列。', 'RabbitMQ,幂等,死信'),
('缓存击穿与互斥重建', '热点 key 失效瞬间大量请求打库。用 Redisson 锁做互斥重建，拿到锁的线程查库回填，其他线程短暂等待后重读缓存；同时加空值缓存防穿透、TTL 随机抖动防雪崩。', 'Redis,缓存,击穿'),
('订单超时取消与支付并发', '订单状态流转统一走 CAS：UPDATE t_order SET status = 1 WHERE order_no = ? AND status = 0。支付回调与超时取消只有一方能成功，失败方按当前状态幂等返回或走退款。', '订单,状态机,并发');