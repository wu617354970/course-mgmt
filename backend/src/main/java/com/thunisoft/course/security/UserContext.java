package com.thunisoft.course.security;

import com.thunisoft.course.common.BizException;

public final class UserContext {
    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    private UserContext() {}

    public static void set(CurrentUser u) { HOLDER.set(u); }

    public static CurrentUser get() { return HOLDER.get(); }

    /** 取当前用户，未登录直接 401 */
    public static CurrentUser require() {
        CurrentUser u = HOLDER.get();
        if (u == null) {
            throw BizException.unauthorized("UNAUTHORIZED", "未登录或登录已过期");
        }
        return u;
    }

    public static void clear() { HOLDER.remove(); }
}
