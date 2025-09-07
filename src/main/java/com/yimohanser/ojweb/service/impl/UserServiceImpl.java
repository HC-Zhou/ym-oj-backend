package com.yimohanser.ojweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yimohanser.ojweb.common.ErrorCode;
import com.yimohanser.ojweb.config.JwtConfig;
import com.yimohanser.ojweb.config.PasswordConfig;
import com.yimohanser.ojweb.constant.CommonConstant;
import com.yimohanser.ojweb.constant.JwtClaimsConstant;
import com.yimohanser.ojweb.context.BaseContext;
import com.yimohanser.ojweb.exception.BusinessException;
import com.yimohanser.ojweb.mapper.UserMapper;
import com.yimohanser.ojweb.model.dto.user.UserQueryRequest;
import com.yimohanser.ojweb.model.entity.User;
import com.yimohanser.ojweb.model.enums.UserRoleEnum;
import com.yimohanser.ojweb.model.vo.LoginUserVO;
import com.yimohanser.ojweb.model.vo.UserVO;
import com.yimohanser.ojweb.service.UserService;
import com.yimohanser.ojweb.utils.JwtUtil;
import com.yimohanser.ojweb.utils.RedisUtil;
import com.yimohanser.ojweb.utils.SqlUtils;
import io.jsonwebtoken.Claims;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.bean.WxOAuth2UserInfo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;

import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

/**
 * 用户服务实现
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource
    private JwtConfig jwtConfig;

    @Resource
    private PasswordConfig passwordConfig;

    @Resource
    private RedisUtil redisUtil;

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        // 1. 校验
        if (StringUtils.isAnyBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        }
        if (userPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }
        // 密码和校验密码相同
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        synchronized (userAccount.intern()) {
            // 账户不能重复
            QueryWrapper<User> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("userAccount", userAccount);
            long count = this.baseMapper.selectCount(queryWrapper);
            if (count > 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
            }
            // 2. 加密
            String encryptPassword = DigestUtils.md5DigestAsHex((passwordConfig.getSalt() + userPassword).getBytes());
            // 3. 插入数据
            User user = new User();
            user.setUserAccount(userAccount);
            user.setUserPassword(encryptPassword);
            boolean saveResult = this.save(user);
            if (!saveResult) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败，数据库错误");
            }
            return user.getId();
        }
    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        // 1. 校验
        if (StringUtils.isAnyBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号错误");
        }
        if (userPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码错误");
        }
        // 2. 加密
        String encryptPassword = DigestUtils.md5DigestAsHex((passwordConfig.getSalt() + userPassword).getBytes());
        // 查询用户是否存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", encryptPassword);
        User user = this.baseMapper.selectOne(queryWrapper);
        // 用户不存在
        if (user == null) {
            log.info("user login failed, userAccount cannot match userPassword");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }
        // 3. 记录用户的登录态
        return this.saveLoginStatus(user);
    }

    @Override
    public LoginUserVO userLoginByMpOpen(WxOAuth2UserInfo wxOAuth2UserInfo, HttpServletRequest request) {
        String unionId = wxOAuth2UserInfo.getUnionId();
        String mpOpenId = wxOAuth2UserInfo.getOpenid();
        // 单机锁
        synchronized (unionId.intern()) {
            // 查询用户是否已存在
            QueryWrapper<User> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("unionId", unionId);
            User user = this.getOne(queryWrapper);
            // 被封号，禁止登录
            if (user != null && UserRoleEnum.BAN.getValue().equals(user.getUserRole())) {
                throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "该用户已被封，禁止登录");
            }
            // 用户不存在则创建
            if (user == null) {
                user = User.builder()
                        .unionId(unionId)
                        .mpOpenId(mpOpenId)
                        .userAvatar(wxOAuth2UserInfo.getHeadImgUrl())
                        .userName(wxOAuth2UserInfo.getNickname())
                        .build();
                boolean result = this.save(user);
                if (!result) {
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, "登录失败");
                }
            }
            // 记录用户的登录态【获取JWT令牌，保存Redis缓存】
            return saveLoginStatus(user);
        }
    }

    /**
     * 获取当前登录用户(具体信息)
     *
     * @param request
     * @return
     */
    @Override
    public User getLoginUserDetail(HttpServletRequest request) {
        try {
            User loginUser = getLoginUser();
            Long userId = loginUser.getId();
            User currentUser = this.getById(userId);
            if (currentUser == null) {
                throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
            }
            return currentUser;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
    }

    /**
     * 是否为管理员
     *
     * @param request
     * @return
     */
    @Override
    public boolean isAdmin(HttpServletRequest request) {
        // 获取当前登录用户
        User user = getLoginUserDetail(request);
        return isAdmin(user);
    }

    @Override
    public boolean isAdmin(User user) {
        return user != null && UserRoleEnum.ADMIN.getValue().equals(user.getUserRole());
    }

    /**
     * 从BaseContext获取当前登录用户
     *
     * @return
     */
    @Override
    public User getLoginUser() {
        Long userId = BaseContext.getCurrentId();
        String userRole = BaseContext.getCurrentUserRole();
        if (userId == null || userRole == null) {
            return null;
        }
        return User.builder().id(userId).userRole(userRole).build();
    }

    /**
     * 用户注销
     *
     * @param request
     */
    @Override
    public boolean userLogout(HttpServletRequest request) {
        // 从请求头中获取token
        String token = request.getHeader(jwtConfig.getTokenName());
        if (StringUtils.isBlank(token)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未登录");
        }
        try {
            Claims claims = JwtUtil.parseJWT(jwtConfig.getSecretKey(), token);
            Long userId = Long.valueOf(claims.get(JwtClaimsConstant.USER_ID).toString());
            redisUtil.deleteAllUserData(userId, token);
            return true;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "注销失败");
        }
    }

    @Override
    public LoginUserVO saveLoginStatus(User user) {
        if (user == null) {
            return null;
        }
        String token;
        // 先检查Redis中是否存在对应的JWT
        Map<String, Object> existingUserData = redisUtil.getUserData(user.getId());
        if (existingUserData != null && existingUserData.get("token") != null) {
            // 如果Redis中存在JWT，直接使用现有的token
            token = (String) existingUserData.get("token");
            // 刷新过期时间，转换为秒
            long expireTime = jwtConfig.getTtl() / 1000;
            redisUtil.refreshAllUserDataExpire(user.getId(), expireTime);
        } else {
            // 如果Redis中不存在JWT，重新生成新的token
            Map<String, Object> claims = new HashMap<>();
            claims.put(JwtClaimsConstant.USER_ID, user.getId());
            claims.put(JwtClaimsConstant.USER_ROLE, user.getUserRole());
            // 创建JWT token
            token = JwtUtil.createJWT(jwtConfig.getSecretKey(), jwtConfig.getTtl(), claims);
            // 将登录状态存储到Redis（状态控制），转换为秒
            long expireTime = jwtConfig.getTtl() / 1000;
            // 使用Hash结构存储用户所有相关数据
            redisUtil.setUserData(user.getId(), token, user.getUserRole(), expireTime);
        }
        
        // 构造返回对象
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        loginUserVO.setToken(token);
        return loginUserVO;
    }

    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVO(List<User> userList) {
        if (CollectionUtils.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream().map(this::getUserVO).collect(Collectors.toList());
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = userQueryRequest.getId();
        String unionId = userQueryRequest.getUnionId();
        String mpOpenId = userQueryRequest.getMpOpenId();
        String userName = userQueryRequest.getUserName();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(id != null, "id", id);
        queryWrapper.eq(StringUtils.isNotBlank(unionId), "unionId", unionId);
        queryWrapper.eq(StringUtils.isNotBlank(mpOpenId), "mpOpenId", mpOpenId);
        queryWrapper.eq(StringUtils.isNotBlank(userRole), "userRole", userRole);
        queryWrapper.like(StringUtils.isNotBlank(userProfile), "userProfile", userProfile);
        queryWrapper.like(StringUtils.isNotBlank(userName), "userName", userName);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;
    }
}
