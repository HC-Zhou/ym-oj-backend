package com.yimohanser.ojweb.context;

/**
 * 基础上下文，用于存储当前线程的用户信息
 */
public class BaseContext {

    private static ThreadLocal<UserContext> threadLocal = new ThreadLocal<>();

    /**
     * 设置当前用户信息
     * @param userId 用户ID
     * @param userRole 用户角色
     */
    public static void setCurrentUser(Long userId, String userRole) {
        threadLocal.set(new UserContext(userId, userRole));
    }

    /**
     * 设置当前用户信息
     * @param userContext 用户上下文
     */
    public static void setCurrentUser(UserContext userContext) {
        threadLocal.set(userContext);
    }

    /**
     * 获取当前用户ID
     * @return 用户ID
     */
    public static Long getCurrentId() {
        UserContext userContext = threadLocal.get();
        return userContext != null ? userContext.getUserId() : null;
    }

    /**
     * 获取当前用户角色
     * @return 用户角色
     */
    public static String getCurrentUserRole() {
        UserContext userContext = threadLocal.get();
        return userContext != null ? userContext.getUserRole() : null;
    }

    /**
     * 获取当前用户上下文
     * @return 用户上下文
     */
    public static UserContext getCurrentUser() {
        return threadLocal.get();
    }

    /**
     * 移除当前用户信息
     */
    public static void removeCurrentUser() {
        threadLocal.remove();
    }
}
