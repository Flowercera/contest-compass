package com.itheima.filter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.mapper.StudentMapper;
import com.itheima.pojo.Result;
import com.itheima.pojo.Student;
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
@Order(1) // 用于控制Filter过滤器的执行顺序
public class TokenFilter implements Filter {

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private StudentMapper studentMapper;

    private static final ObjectMapper mapper = new ObjectMapper(); // JSON 序列化器，static final 全局复用

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        // 跨域时浏览器会先发一个 OPTIONS 预检请求，这个请求不带 token，所以必须放行。
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String path = req.getRequestURI();// 获取请求 URI，如 /api/admin/xxx
        boolean adminPath = path.startsWith("/api/admin");// 是否管理员接口
        boolean studentPath = path.startsWith("/api/student");// 是否学生接口
        if (!adminPath && !studentPath) {
            chain.doFilter(request, response);// 非管理员接口，也非学生接口，放行
            return;
        }

        if (path.equals("/api/admin/login")
                || path.equals("/api/student/register")
                || path.equals("/api/student/login")
                || path.equals("/api/student/email-code")) {
            chain.doFilter(request, response);// 登录、注册、发码不需要 token，直接放行
            return;
        }

        String authHeader = req.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeUnauthorized(resp, "未登录或登录已过期");// 从请求头中获取 token，标准 JWT 请求头格式为 Authorization: Bearer <token>， 没有 token 或格式不对，返回 401
            return;
        }

        String token = authHeader.substring(7); // 去掉 "Bearer "（正好 7 个字符），拿到纯 token
        boolean expired = studentPath
                ? jwtUtils.isStudentTokenExpired(token)
                : jwtUtils.isAdminTokenExpired(token);
        if (expired) {// 按接口归属选用对应密钥校验，管理端与学生端 token 无法互相解析
            writeUnauthorized(resp, "登录已过期，请重新登录");
            return;
        }

        try {
            var claims = studentPath
                    ? jwtUtils.parseStudentToken(token)
                    : jwtUtils.parseAdminToken(token);// 解析 token，获取载荷部分（Claims）
            if (studentPath) {// 学生接口分支
                Long userId = claims.get("userId", Long.class);
                if (!"student".equals(claims.get("tokenType", String.class)) || userId == null) {
                    writeUnauthorized(resp, "Token 无效");// token 类型不是 student 或没 id，拒绝访问
                    return;
                }
                // 学生接口每次请求校验账号状态，禁用账号立即失效。
                // Filter 内异常不会进入 @RestControllerAdvice，数据库异常必须自行兜底。
                Student student;
                try {
                    student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                            .select(Student::getStatus)
                            .eq(Student::getId, userId));
                } catch (Exception e) {
                    writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "服务暂时不可用，请稍后再试");
                    return;
                }
                if (student == null) {
                    writeUnauthorized(resp, "Token 无效");
                    return;
                }
                if (student.getStatus() == null || student.getStatus() != 1) {
                    writeUnauthorized(resp, "账号已被禁用");
                    return;
                }
                req.setAttribute("studentId", userId);// 把学生 id 放进请求属性，供后续 Controller 使用
            } else { // 管理员接口分支
                Long adminId = claims.get("adminId", Long.class);
                if (adminId == null) {
                    writeUnauthorized(resp, "Token 无效");
                    return;
                }
                req.setAttribute("adminId", adminId);
            }
        } catch (Exception e) {
            writeUnauthorized(resp, "Token 无效");// 解析异常（token 被篡改/不合法），返回 401
            return;
        }

        chain.doFilter(request, response);// 校验全部通过，放行请求
    }

    // 统一以 401 + JSON 形式返回错误信息，而不是抛异常
    private void writeUnauthorized(HttpServletResponse resp, String msg) throws IOException {
        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(mapper.writeValueAsString(Result.error(msg)));
    }

    // 基础设施异常（无法交给全局异常处理器）以指定状态码 + JSON 返回
    private void writeError(HttpServletResponse resp, int status, String msg) throws IOException {
        resp.setStatus(status);
        resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(mapper.writeValueAsString(Result.error(msg)));
    }
}
