package com.jxust.homework.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * JWT 登录拦截器：
 * 1. 校验 Authorization: Bearer <token>
 * 2. 按路径前缀做角色校验（/api/admin/** -> ADMIN，/api/teacher/** -> TEACHER，/api/student/** -> STUDENT）
 * 3. 将当前用户写入 UserContext
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        // 附件读取接口允许匿名访问（上传 /api/files/upload 仍需登录）
        if (HttpMethod.GET.matches(request.getMethod()) && request.getRequestURI().startsWith("/api/files/")) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return writeError(response, 401, "未登录或登录已过期");
        }
        JwtPayload payload = jwtUtil.parseToken(auth.substring(7));
        if (payload == null) {
            return writeError(response, 401, "未登录或登录已过期");
        }
        String uri = request.getRequestURI();
        String role = payload.role();
        if (uri.startsWith("/api/admin/") && !"ADMIN".equals(role)) {
            return writeError(response, 403, "无权限执行该操作");
        }
        if (uri.startsWith("/api/teacher/") && !"TEACHER".equals(role)) {
            return writeError(response, 403, "无权限执行该操作");
        }
        if (uri.startsWith("/api/student/") && !"STUDENT".equals(role)) {
            return writeError(response, 403, "无权限执行该操作");
        }
        UserContext.set(new LoginUser(payload.userId(), role));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean writeError(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + message + "\",\"data\":null}");
        return false;
    }
}