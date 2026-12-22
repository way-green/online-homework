package com.codehive.homework.common;

import com.codehive.homework.entity.User;
import com.codehive.homework.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * 认证 + 基于 @Roles 的授权拦截器。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BizException(401, "未登录或登录已过期");
        }
        JwtUtil.Claims claims = jwtUtil.parse(header.substring(7).trim());
        if (claims == null || claims.uid() == null) {
            throw new BizException(401, "登录已过期，请重新登录");
        }
        User user = userMapper.findById(claims.uid());
        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
            throw new BizException(401, "账号不存在或已被停用");
        }
        AuthContext.set(new AuthContext.CurrentUser(user.getId(), user.getUsername(), user.getRealName(), user.getRole()));

        Roles roles = handlerMethod.getMethodAnnotation(Roles.class);
        if (roles == null) {
            roles = handlerMethod.getBeanType().getAnnotation(Roles.class);
        }
        if (roles != null && Arrays.stream(roles.value()).noneMatch(r -> r.equals(user.getRole()))) {
            throw new BizException(403, "当前角色无权执行该操作");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }
}