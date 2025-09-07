package com.yimohanser.ojweb.utils;

import cn.hutool.core.util.BooleanUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Redis工具类 - 实现JWT+Redis状态控制架构
 * JWT负责身份传递，Redis负责状态控制
 * 使用Hash结构减少Redis中的key数量
 */
@Component
@Slf4j
public class RedisUtil {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 用户数据Hash前缀 - 存储用户所有相关数据
     * Key: user:data:{userId}
     * Value: Hash结构包含token、userRole
     */
    private static final String USER_DATA_PREFIX = "user:data:";

    /**
     * Token到用户ID映射前缀 - 用于快速通过token查找用户ID
     * Key: token:user:{token}
     * Value: 用户ID
     */
    private static final String TOKEN_USER_PREFIX = "token:user:";

    /**
     * Hash字段常量
     */
    private static final String FIELD_TOKEN = "token";
    private static final String FIELD_USER_ROLE = "userRole";

    /**
     * 存储用户完整数据到Redis Hash
     *
     * @param userId     用户ID
     * @param token      JWT token
     * @param userRole   用户角色
     * @param expireTime 过期时间（秒）
     */
    public void setUserData(Long userId, String token, String userRole, long expireTime) {
        String key = USER_DATA_PREFIX + userId;
        Map<String, Object> userData = new HashMap<>();
        userData.put(FIELD_TOKEN, token);
        userData.put(FIELD_USER_ROLE, userRole);

        redisTemplate.opsForHash().putAll(key, userData);
        redisTemplate.expire(key, expireTime, TimeUnit.SECONDS);

        // 同时存储token到用户ID的映射
        String tokenKey = TOKEN_USER_PREFIX + token;
        redisTemplate.opsForValue().set(tokenKey, userId, expireTime, TimeUnit.SECONDS);

        log.debug("存储用户完整数据到Redis，用户ID: {}, token: {}", userId, token);
    }

    /**
     * 从Redis获取用户完整数据
     *
     * @param userId 用户ID
     * @return 用户数据Map
     */
    public Map<String, Object> getUserData(Long userId) {
        String key = USER_DATA_PREFIX + userId;
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        if (entries.isEmpty()) {
            log.debug("Redis中不存在用户数据，用户ID: {}", userId);
            return null;
        }

        Map<String, Object> userData = new HashMap<>();
        userData.put(FIELD_TOKEN, entries.get(FIELD_TOKEN));
        userData.put(FIELD_USER_ROLE, entries.get(FIELD_USER_ROLE));

        log.debug("从Redis获取用户数据，用户ID: {}", userId);
        return userData;
    }

    /**
     * 从token获取用户ID
     *
     * @param token JWT token
     * @return 用户ID
     */
    public Long getUserIdFromToken(String token) {
        String key = TOKEN_USER_PREFIX + token;
        Object value = redisTemplate.opsForValue().get(key);
        if (value != null) {
            log.debug("从token获取用户ID，token: {}, 用户ID: {}", token, value);
            return Long.valueOf(value.toString());
        }
        return null;
    }

    /**
     * 验证JWT token是否有效
     *
     * @param userId 用户ID
     * @param token  JWT token
     * @return 是否有效
     */
    public boolean validateJwtToken(Long userId, String token) {
        Map<String, Object> userData = getUserData(userId);
        if (userData != null) {
            String storedToken = (String) userData.get(FIELD_TOKEN);
            if (storedToken != null && storedToken.equals(token)) {
                log.debug("JWT token验证成功，用户ID: {}", userId);
                return true;
            }
        }
        log.debug("JWT token验证失败，用户ID: {}", userId);
        return false;
    }

    /**
     * 删除用户所有数据
     *
     * @param userId 用户ID
     * @param token  JWT token
     */
    public void deleteUserData(Long userId, String token) {
        // 删除用户数据Hash
        String userKey = USER_DATA_PREFIX + userId;
        redisTemplate.delete(userKey);

        // 删除token映射
        String tokenKey = TOKEN_USER_PREFIX + token;
        redisTemplate.delete(tokenKey);

        log.debug("删除用户所有数据，用户ID: {}", userId);
    }

    /**
     * 刷新用户数据过期时间
     *
     * @param userId     用户ID
     * @param expireTime 过期时间（秒）
     */
    public void refreshUserDataExpire(Long userId, long expireTime) {
        String key = USER_DATA_PREFIX + userId;
        redisTemplate.expire(key, expireTime, TimeUnit.SECONDS);
        log.debug("刷新用户数据过期时间，用户ID: {}, 过期时间: {}秒", userId, expireTime);
    }

    /**
     * 从Redis获取用户角色
     *
     * @param userId 用户ID
     * @return 用户角色
     */
    public String getUserRole(Long userId) {
        Map<String, Object> userData = getUserData(userId);
        if (userData != null) {
            return (String) userData.get(FIELD_USER_ROLE);
        }
        return null;
    }

    /**
     * 从Redis获取用户基本信息（兼容性方法）
     *
     * @param userId 用户ID
     * @return 用户信息Map，包含userId和userRole
     */
    public Map<String, Object> getUserInfo(Long userId) {
        Map<String, Object> userData = getUserData(userId);
        if (userData != null) {
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("userId", userId);
            userInfo.put("userRole", userData.get(FIELD_USER_ROLE));
            return userInfo;
        }
        return null;
    }

    /**
     * 检查用户是否在线
     *
     * @param userId 用户ID
     * @return 是否在线
     */
    public boolean isUserOnline(Long userId) {
        String key = USER_DATA_PREFIX + userId;
        Boolean exists = redisTemplate.hasKey(key);
        log.debug("检查用户在线状态，用户ID: {}, 在线: {}", userId, exists);
        return BooleanUtil.isTrue(exists);
    }

    /**
     * 批量删除用户所有相关数据（注销时使用）
     *
     * @param userId 用户ID
     * @param token  JWT token
     */
    public void deleteAllUserData(Long userId, String token) {
        deleteUserData(userId, token);
        log.info("批量删除用户所有相关数据，用户ID: {}", userId);
    }

    /**
     * 刷新所有用户相关数据的过期时间
     *
     * @param userId     用户ID
     * @param expireTime 过期时间（秒）
     */
    public void refreshAllUserDataExpire(Long userId, long expireTime) {
        refreshUserDataExpire(userId, expireTime);
        log.debug("刷新所有用户相关数据过期时间，用户ID: {}, 过期时间: {}秒", userId, expireTime);
    }

    /**
     * 强制用户下线（管理员功能）
     *
     * @param userId 用户ID
     * @return 是否成功
     */
    public boolean forceUserOffline(Long userId) {
        try {
            // 获取用户数据
            Map<String, Object> userData = getUserData(userId);
            if (userData != null) {
                String token = (String) userData.get(FIELD_TOKEN);
                // 批量删除所有用户数据
                deleteAllUserData(userId, token);
                log.info("强制用户下线成功，用户ID: {}", userId);
                return true;
            }
            return false;
        } catch (Exception ex) {
            log.error("强制用户下线失败，用户ID: {}, 错误: {}", userId, ex.getMessage());
            return false;
        }
    }

    /**
     * 获取用户登录统计信息
     *
     * @param userId 用户ID
     * @return 登录统计信息
     */
    public Map<String, Object> getUserLoginStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 检查是否在线
        stats.put("isOnline", isUserOnline(userId));

        // 获取用户数据
        Map<String, Object> userData = getUserData(userId);
        if (userData != null) {
            stats.put("userRole", userData.get(FIELD_USER_ROLE));
        }

        log.debug("获取用户登录统计信息，用户ID: {}", userId);
        return stats;
    }

    /**
     * 检查token是否即将过期（提前5分钟）
     *
     * @param userId 用户ID
     * @return 是否即将过期
     */
    public boolean isTokenExpiringSoon(Long userId) {
        String key = USER_DATA_PREFIX + userId;
        Long expireTime = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        // 5分钟内过期
        if (expireTime != null && expireTime > 0 && expireTime <= 300) {
            log.debug("Token即将过期，用户ID: {}, 剩余时间: {}秒", userId, expireTime);
            return true;
        }
        return false;
    }

    /**
     * 获取在线用户数量
     *
     * @return 在线用户数量
     */
    public long getOnlineUserCount() {
        try {
            // 使用SCAN命令获取所有用户数据key
            String pattern = USER_DATA_PREFIX + "*";
            return redisTemplate.keys(pattern).size();
        } catch (Exception ex) {
            log.error("获取在线用户数量失败: {}", ex.getMessage());
            return 0;
        }
    }
}
