package gpa.calculator.web;

import gpa.calculator.service.HashService;
import gpa.calculator.service.LoginSessionService;
import gpa.calculator.service.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/gpa/auth")
public class AuthController {
    private final StudentService students;
    private final HashService hashes;
    private final LoginSessionService loginSessions;

    public AuthController(StudentService students, HashService hashes, LoginSessionService loginSessions) {
        this.students = students;
        this.hashes = hashes;
        this.loginSessions = loginSessions;
    }

    @PostMapping("/student/login")
    public Map<String, Object> studentLogin(@Valid @RequestBody StudentLoginRequest body,
                                            HttpServletRequest request) {
        String name = students.authenticate(body.name(), body.password())
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "姓名或密码错误，请重试 / Incorrect name or password"));
        HttpSession session = replaceSession(request);
        String studentHash = hashes.studentHash(name);
        session.setAttribute(AuthSupport.STUDENT_HASH, studentHash);
        session.setAttribute(AuthSupport.STUDENT_NAME, name);
        loginSessions.replace("student:" + studentHash, session);
        return ApiResponse.ok(sessionData(session));
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ApiResponse.ok(Map.of("loggedOut", true));
    }

    @GetMapping("/session")
    public Map<String, Object> session(HttpSession session) {
        if (session.getAttribute(AuthSupport.CSRF_TOKEN) == null) {
            session.setAttribute(AuthSupport.CSRF_TOKEN, AuthSupport.newCsrfToken());
        }
        return ApiResponse.ok(sessionData(session));
    }

    private Map<String, Object> sessionData(HttpSession session) {
        Map<String, Object> result = new LinkedHashMap<>();
        String studentName = (String) session.getAttribute(AuthSupport.STUDENT_NAME);
        result.put("authenticated", studentName != null);
        result.put("role", studentName == null ? "guest" : "student");
        result.put("name", studentName);
        result.put("csrfToken", session.getAttribute(AuthSupport.CSRF_TOKEN));
        return result;
    }

    private HttpSession replaceSession(HttpServletRequest request) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(AuthSupport.CSRF_TOKEN, AuthSupport.newCsrfToken());
        return session;
    }

    public record StudentLoginRequest(
            @NotBlank(message = "请输入学生姓名") @Size(max = 80, message = "姓名最多 80 个字符") String name,
            @NotBlank(message = "请输入密码") @Size(min = 8, max = 200, message = "密码长度须为 8–200 个字符") String password) {
        @Override
        public String toString() {
            return "StudentLoginRequest[name=" + name + ", password=<redacted>]";
        }
    }
}
