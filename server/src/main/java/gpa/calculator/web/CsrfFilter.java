package gpa.calculator.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class CsrfFilter extends OncePerRequestFilter {
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean loginRequest = path.equals("/api/gpa/auth/student/login");
        if (!path.startsWith("/api/gpa/") || SAFE_METHODS.contains(request.getMethod()) || loginRequest) {
            filterChain.doFilter(request, response);
            return;
        }
        HttpSession session = request.getSession(false);
        if (!path.startsWith("/api/gpa/auth/") && (session == null
                || session.getAttribute(AuthSupport.STUDENT_HASH) == null
                || session.getAttribute(AuthSupport.STUDENT_NAME) == null)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"success\":false,\"message\":\"请先使用学生姓名和密码登录 / Please sign in with your student name and password\"}");
            return;
        }
        String expected = session == null ? null : (String) session.getAttribute(AuthSupport.CSRF_TOKEN);
        String actual = request.getHeader("X-CSRF-Token");
        if (expected == null || actual == null || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8))) {
            boolean sessionExpired = expected == null;
            response.setStatus(sessionExpired ? HttpServletResponse.SC_UNAUTHORIZED : HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(sessionExpired
                    ? "{\"success\":false,\"message\":\"Your session has expired. Please sign in again. / 登录状态已失效，请重新登录\"}"
                    : "{\"success\":false,\"message\":\"安全校验失败，请刷新页面后重试\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
