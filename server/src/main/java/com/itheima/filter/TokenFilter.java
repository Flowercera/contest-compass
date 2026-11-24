package com.itheima.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.pojo.Result;
import com.itheima.utils.JwtUtils;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Order(1)
public class TokenFilter implements Filter {

    @Autowired
    private JwtUtils jwtUtils;

    private static final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String path = req.getRequestURI();
        boolean adminPath = path.startsWith("/api/admin");
        boolean studentPath = path.startsWith("/api/student");
        if (!adminPath && !studentPath) {
            chain.doFilter(request, response);
            return;
        }

        if (path.equals("/api/admin/login")
                || path.equals("/api/student/register")
                || path.equals("/api/student/login")) {
            chain.doFilter(request, response);
            return;
        }

        String authHeader = req.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeUnauthorized(resp, "未登录或登录已过期");
            return;
        }

        String token = authHeader.substring(7);
        if (jwtUtils.isTokenExpired(token)) {
            writeUnauthorized(resp, "登录已过期，请重新登录");
            return;
        }

        try {
            var claims = jwtUtils.parseToken(token);
            if (studentPath) {
                Long userId = claims.get("userId", Long.class);
                if (!"student".equals(claims.get("tokenType", String.class)) || userId == null) {
                    writeUnauthorized(resp, "Token 无效");
                    return;
                }
                req.setAttribute("studentId", userId);
            } else {
                Long adminId = claims.get("adminId", Long.class);
                if (adminId == null) {
                    writeUnauthorized(resp, "Token 无效");
                    return;
                }
                req.setAttribute("adminId", adminId);
                req.setAttribute("adminRole", claims.get("role", Integer.class));
            }
        } catch (Exception e) {
            writeUnauthorized(resp, "Token 无效");
            return;
        }

        chain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse resp, String msg) throws IOException {
        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(mapper.writeValueAsString(Result.error(msg)));
    }
}
