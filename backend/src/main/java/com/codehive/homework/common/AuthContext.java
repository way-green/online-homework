package com.codehive.homework.common;

/**
 * 当前登录用户上下文（ThreadLocal），由 AuthInterceptor 写入并在请求结束后清理。
 */
public class AuthContext {

    public record CurrentUser(Long id, String username, String realName, String role) {
        public boolean isAdmin() {
            return "ADMIN".equals(role);
        }

        public boolean isTeacher() {
            return "TEACHER".equals(role);
        }

        public boolean isAssistant() {
            return "ASSISTANT".equals(role);
        }

        public boolean isStudent() {
            return "STUDENT".equals(role);
        }
    }

    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    public static void set(CurrentUser user) {
        HOLDER.set(user);
    }

    public static CurrentUser get() {
        CurrentUser u = HOLDER.get();
        if (u == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        return u;
    }

    public static Long userId() {
        return get().id();
    }

    public static String role() {
        return get().role();
    }

    public static void clear() {
        HOLDER.remove();
    }
}