package com.yimohanser.ojweb.interceptor;

import com.yimohanser.ojweb.config.JwtConfig;
import com.yimohanser.ojweb.constant.JwtClaimsConstant;
import com.yimohanser.ojweb.context.BaseContext;
import com.yimohanser.ojweb.utils.JwtUtil;
import com.yimohanser.ojweb.utils.RedisUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * jwt令牌校验的拦截器
 * @author huacong
 */
@Component
@Slf4j
public class JwtTokenInterceptor implements HandlerInterceptor {

    @Resource
    private JwtConfig jwtProperties;

    @Resource
    private RedisUtil redisUtil;

    /**
     * 校验jwt - 实现JWT+Redis状态控制架构
     *
     * @param request
     * @param response
     * @param handler
     * @return
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 判断当前拦截到的是Controller的方法还是其他资源
        if (!(handler instanceof HandlerMethod)) {
            //当前拦截到的不是动态方法，直接放行
            return true;
        }
        // 1、从请求头中获取令牌
        String token = request.getHeader(jwtProperties.getTokenName());
        if (token == null || token.trim().isEmpty()) {
            response.setStatus(401);
            return false;
        }
        // 2、校验令牌
        try {
            // 2.1 解析JWT获取用户ID和角色
            Claims claims = JwtUtil.parseJWT(jwtProperties.getSecretKey(), token);
            Long userId = Long.valueOf(claims.get(JwtClaimsConstant.USER_ID).toString());
            String userRole = (String) claims.get(JwtClaimsConstant.USER_ROLE);
            // 2.2 验证Redis中是否存在该token
            if (!redisUtil.validateJwtToken(userId, token)) {
                log.warn("【JWT】Redis中不存在该token，用户ID: {}", userId);
                response.setStatus(401);
                return false;
            }
            // 2.3 检查用户是否在线
            if (!redisUtil.isUserOnline(userId)) {
                log.warn("【JWT】用户不在线，用户ID: {}", userId);
                response.setStatus(401);
                return false;
            }
            // 2.4 刷新所有用户相关数据的过期时间
            long expireTime = jwtProperties.getTtl() / 1000;
            redisUtil.refreshAllUserDataExpire(userId, expireTime);
            // 2.5 设置用户上下文
            BaseContext.setCurrentUser(userId, userRole);
            // 3、通过，放行
            return true;
        } catch (Exception ex) {
            // 4、不通过，响应401状态码
            response.setStatus(401);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        BaseContext.removeCurrentUser();
    }
}
