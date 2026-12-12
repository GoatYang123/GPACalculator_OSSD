package gpa.calculator.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Rejects plaintext HTTP in production and enables HSTS on secure responses. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class HttpsRequiredFilter extends OncePerRequestFilter {
    private final boolean requireHttps;

    public HttpsRequiredFilter(@Value("${gpa.require-https:true}") boolean requireHttps) {
        this.requireHttps = requireHttps;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (request.isSecure()) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
            filterChain.doFilter(request, response);
            return;
        }
        if (!requireHttps) {
            filterChain.doFilter(request, response);
            return;
        }
        response.setStatus(426);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"success\":false,\"message\":\"HTTPS is required. Please reopen this site using https://. / 为保护密码和成绩，请通过 HTTPS 访问本站。\"}");
    }
}
