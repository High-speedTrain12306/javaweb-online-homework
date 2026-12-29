package com.jxust.homework.security;

import com.jxust.homework.common.BusinessException;
import com.jxust.homework.common.Result;

/**
 * 基于 ThreadLocal 的登录用户上下文
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long requireUserId() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(Result.UNAUTHORIZED, "未登录或登录已过期");
        }
        return user.id();
    }

    public static String requireRole() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(Result.UNAUTHORIZED, "未登录或登录已过期");
        }
        return user.role();
    }

    public static void clear() {
        HOLDER.remove();
    }
}