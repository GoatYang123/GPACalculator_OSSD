package gpa.calculator;

import com.fasterxml.jackson.databind.ObjectMapper;
import gpa.calculator.web.AuthSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GpaCalculatorIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.update("DELETE FROM gpa_assessments");
        jdbc.update("DELETE FROM gpa_courses");
    }

    @Test
    void rootOpensCalculator() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/gpa.html"));
        mvc.perform(get("/gpa.html"))
                .andExpect(status().isOk());
    }

    @Test
    void onlyRegisteredNameAndCorrectPasswordCanLogin() throws Exception {
        mvc.perform(post("/api/gpa/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"名单外学生\",\"password\":\"GpaTest!2026\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("姓名或密码错误，请重试 / Incorrect name or password"));
        mvc.perform(post("/api/gpa/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"张三\",\"password\":\"WrongPassword!2026\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("姓名或密码错误，请重试 / Incorrect name or password"));
        mvc.perform(post("/api/gpa/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"张三\"}"))
                .andExpect(status().isBadRequest());

        MvcResult result = mvc.perform(post("/api/gpa/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("name", "张三", "password", "GpaTest!2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("student"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session.getAttribute(AuthSupport.STUDENT_HASH).toString()).hasSize(64);
        assertThat(session.getAttribute(AuthSupport.STUDENT_NAME)).isEqualTo("张三");
        assertThat(session.getAttribute("password")).isNull();
    }

    @Test
    void calculationRequiresLoginAndCsrf() throws Exception {
        mvc.perform(post("/api/gpa/calculate")
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isUnauthorized());
        MockHttpSession anonymous = new MockHttpSession();
        anonymous.setAttribute(AuthSupport.CSRF_TOKEN, "anonymous-csrf");
        mvc.perform(post("/api/gpa/calculate").session(anonymous)
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isUnauthorized());
        Login login = login("张三");
        mvc.perform(post("/api/gpa/calculate").session(login.session)
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/gpa/calculate").session(login.session)
                        .header("X-CSRF-Token", login.csrf)
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentGrade").value(87.0))
                .andExpect(jsonPath("$.data.requiredRemainingAverage").value(77.0));
    }

    @Test
    void studentCanSaveReloadAndUpdateGradesByCourse() throws Exception {
        Login login = login("张三");
        saveCourse(login, "ICS3U", 85);

        mvc.perform(get("/api/gpa/course").param("subject", "ICS3U").session(login.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subject").value("ICS3U"))
                .andExpect(jsonPath("$.data.target").value(80.0))
                .andExpect(jsonPath("$.data.assessments.length()").value(3))
                .andExpect(jsonPath("$.data.assessments[0].score").value(85.0))
                .andExpect(jsonPath("$.data.assessments[2].score").doesNotExist())
                .andExpect(jsonPath("$.data.calculation.requiredRemainingAverage").value(77.0));

        mvc.perform(put("/api/gpa/course").session(login.session)
                        .header("X-CSRF-Token", login.csrf)
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 90)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.calculation.currentGrade").value(88.67));
        mvc.perform(get("/api/gpa/course").param("subject", "ics3u").session(login.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assessments[0].score").value(90.0));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM gpa_courses", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM gpa_assessments", Long.class)).isEqualTo(3);
    }

    @Test
    void savedGradesArePrivateAndSeparatedByStudent() throws Exception {
        Login first = login("张三");
        Login second = login("李四");
        saveCourse(first, "ICS3U", 85);

        mvc.perform(get("/api/gpa/course").param("subject", "ICS3U").session(second.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get("/api/gpa/courses").session(second.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        saveCourse(second, "ICS3U", 95);
        mvc.perform(get("/api/gpa/course").param("subject", "ICS3U").session(first.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assessments[0].score").value(85.0));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM gpa_courses", Long.class)).isEqualTo(2);
    }

    @Test
    void studentCanSaveMultipleCourses() throws Exception {
        Login login = login("张三");
        saveCourse(login, "ICS3U", 85);
        saveCourse(login, "ENG4U", 90);
        mvc.perform(get("/api/gpa/courses").session(login.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void studentCanDeleteOnlyTheirOwnSelectedCourse() throws Exception {
        Login first = login("张三");
        Login second = login("李四");
        saveCourse(first, "ICS3U", 85);
        saveCourse(first, "ENG4U", 90);
        saveCourse(second, "ICS3U", 95);

        mvc.perform(delete("/api/gpa/course").param("subject", "ics3u").session(first.session)
                        .header("X-CSRF-Token", first.csrf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(true));
        mvc.perform(get("/api/gpa/course").param("subject", "ICS3U").session(first.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get("/api/gpa/courses").session(first.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].subject").value("ENG4U"));
        mvc.perform(get("/api/gpa/course").param("subject", "ICS3U").session(second.session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assessments[0].score").value(95.0));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM gpa_courses", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM gpa_assessments", Long.class)).isEqualTo(6);

        mvc.perform(delete("/api/gpa/course").param("subject", "ICS3U").session(first.session)
                        .header("X-CSRF-Token", first.csrf))
                .andExpect(status().isNotFound());
    }

    @Test
    void everyGradeEndpointRequiresStudentLoginAndWritesRequireCsrf() throws Exception {
        mvc.perform(get("/api/gpa/courses")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/gpa/course").param("subject", "ICS3U"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/gpa/course")
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/gpa/course").param("subject", "ICS3U"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/gpa/calculate")
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isUnauthorized());

        Login login = login("张三");
        mvc.perform(put("/api/gpa/course").session(login.session)
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/gpa/course").param("subject", "ICS3U").session(login.session))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/gpa/calculate").session(login.session)
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest("ICS3U", 85)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidGradesAreNotSaved() throws Exception {
        Login login = login("张三");
        mvc.perform(put("/api/gpa/course").session(login.session)
                        .header("X-CSRF-Token", login.csrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject":"ICS3U","target":80,"assessments":[
                                  {"name":"Quiz","category":"QUIZ","weight":60,"score":85},
                                  {"name":"Project","category":"PROJECT","weight":50,"score":null}
                                ]}
                                """))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM gpa_courses", Long.class)).isZero();
    }

    @Test
    void logoutPreventsFurtherAccessToSavedGrades() throws Exception {
        Login login = login("张三");
        saveCourse(login, "ICS3U", 85);
        mvc.perform(post("/api/gpa/auth/logout").session(login.session)
                        .header("X-CSRF-Token", login.csrf))
                .andExpect(status().isOk());
        mvc.perform(get("/api/gpa/courses").session(login.session))
                .andExpect(status().isUnauthorized());
    }

    private void saveCourse(Login login, String subject, int score) throws Exception {
        mvc.perform(put("/api/gpa/course").session(login.session)
                        .header("X-CSRF-Token", login.csrf)
                        .contentType(MediaType.APPLICATION_JSON).content(gpaRequest(subject, score)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.savedAt").isNotEmpty());
    }

    private static String gpaRequest(String subject, int score) {
        return """
                {"subject":"%s","target":80,"assessments":[
                  {"name":"Quiz 1","category":"QUIZ","weight":10,"score":%d},
                  {"name":"Assignment 1","category":"ASSIGNMENT","weight":20,"score":88},
                  {"name":"Project 1","category":"PROJECT","weight":20,"score":null}
                ]}
                """.formatted(subject, score);
    }

    private Login login(String name) throws Exception {
        MvcResult result = mvc.perform(post("/api/gpa/auth/student/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("name", name, "password", "GpaTest!2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("student"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        String csrf = session.getAttribute(AuthSupport.CSRF_TOKEN).toString();
        return new Login(session, csrf);
    }

    private record Login(MockHttpSession session, String csrf) {
    }
}
