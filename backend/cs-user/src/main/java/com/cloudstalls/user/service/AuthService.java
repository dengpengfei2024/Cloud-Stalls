package com.cloudstalls.user.service;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.context.LoginUser;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.common.util.JwtProperties;
import com.cloudstalls.common.util.JwtUtils;
import com.cloudstalls.common.util.RedisKeys;
import com.cloudstalls.user.dto.LoginVO;
import com.cloudstalls.user.dto.SendCodeVO;
import com.cloudstalls.user.dto.UserVO;
import com.cloudstalls.user.entity.User;
import com.cloudstalls.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;

/**
 * 认证服务：手机号 + 验证码（对齐黑马点评方案，token 换成 JWT）
 * <p>
 * Redis：
 * auth:sms:{phone}        验证码，5 分钟
 * auth:sms:limit:{phone}  60 秒发送限频
 * auth:token:{userId}     登录态版本号，登出 INCR 使旧 token 失效
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration SEND_INTERVAL = Duration.ofSeconds(60);
    private static final Duration TOKEN_VERSION_TTL = Duration.ofDays(7);

    private final UserMapper userMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final JwtUtils jwtUtils;
    private final JwtProperties jwtProperties;

    @Value("${cs.sms.mock:true}")
    private boolean smsMock;

    public SendCodeVO sendCode(String phone) {
        Boolean firstInWindow = stringRedisTemplate.opsForValue()
                .setIfAbsent(RedisKeys.smsLimit(phone), "1", SEND_INTERVAL);
        if (!Boolean.TRUE.equals(firstInWindow)) {
            throw new BizException(ErrorCode.REPEAT_SUBMIT, "验证码发送过于频繁，请 60 秒后再试");
        }
        String code = RandomUtil.randomNumbers(6);
        stringRedisTemplate.opsForValue().set(RedisKeys.smsCode(phone), code, CODE_TTL);
        if (smsMock) {
            log.info("[MOCK 短信] phone={}, code={}", phone, code);
            return new SendCodeVO(true, code, (int) CODE_TTL.toSeconds());
        }
        // 真实短信通道接入点：调用阿里云/腾讯云短信 SDK
        log.info("[短信已发送] phone={}", phone);
        return new SendCodeVO(false, null, (int) CODE_TTL.toSeconds());
    }

    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(String phone, String code) {
        String cached = stringRedisTemplate.opsForValue().get(RedisKeys.smsCode(phone));
        if (!StringUtils.hasText(cached) || !cached.equals(code)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "验证码错误或已过期");
        }
        stringRedisTemplate.delete(RedisKeys.smsCode(phone));

        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getPhone, phone));
        if (user == null) {
            user = createConsumer(phone);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被禁用");
        }

        int version = currentTokenVersion(user.getId());
        LoginUser loginUser = new LoginUser(user.getId(), user.getTenantId(), user.getUserType(), version);
        String token = jwtUtils.createToken(loginUser);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setExpiresIn(jwtProperties.getExpireMinutes() * 60);
        vo.setUser(toVO(user));
        return vo;
    }

    public void logout() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        String key = RedisKeys.tokenVersion(userId);
        stringRedisTemplate.opsForValue().increment(key);
        stringRedisTemplate.expire(key, TOKEN_VERSION_TTL);
    }

    public UserVO me() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return toVO(user);
    }

    public UserVO updateProfile(String nickname, String avatar) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        User user = new User();
        user.setId(userId);
        user.setNickname(nickname);
        user.setAvatar(avatar);
        userMapper.updateById(user);
        return toVO(userMapper.selectById(userId));
    }

    private User createConsumer(String phone) {
        User user = new User();
        user.setTenantId(1L);
        user.setPhone(phone);
        user.setNickname("摊友" + phone.substring(phone.length() - 4));
        user.setUserType(4);
        user.setStatus(1);
        userMapper.insert(user);
        log.info("新用户注册成功: id={}, phone={}", user.getId(), phone);
        return user;
    }

    private int currentTokenVersion(Long userId) {
        String key = RedisKeys.tokenVersion(userId);
        String value = stringRedisTemplate.opsForValue().get(key);
        if (value == null) {
            stringRedisTemplate.opsForValue().set(key, "0", TOKEN_VERSION_TTL);
            return 0;
        }
        return Integer.parseInt(value);
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setTenantId(user.getTenantId());
        vo.setPhone(maskPhone(user.getPhone()));
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setUserType(user.getUserType());
        vo.setStatus(user.getStatus());
        return vo;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}