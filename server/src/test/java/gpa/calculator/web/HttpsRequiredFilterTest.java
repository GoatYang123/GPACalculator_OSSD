package gpa.calculator.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class HttpsRequiredFilterTest {
    @Test
    void productionRejectsHttpBeforeControllerOrLaterFilters() throws Exception {
        HttpsRequiredFilter filter = new HttpsRequiredFilter(true);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/gpa/calculate");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(426);
        assertThat(response.getContentType()).isEqualTo("application/json;charset=UTF-8");
        assertThat(response.getContentAsString()).contains("HTTPS is required");
        assertThat(response.getHeader("Strict-Transport-Security")).isNull();
        verifyNoInteractions(chain);
    }

    @Test
    void httpsPassesAndReceivesHsts() throws Exception {
        HttpsRequiredFilter filter = new HttpsRequiredFilter(true);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/gpa/courses");
        request.setSecure(true);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("Strict-Transport-Security"))
                .isEqualTo("max-age=31536000; includeSubDomains");
        verify(chain).doFilter(request, response);
    }

    @Test
    void localDevelopmentCanExplicitlyAllowHttp() throws Exception {
        HttpsRequiredFilter filter = new HttpsRequiredFilter(false);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/gpa.html");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("Strict-Transport-Security")).isNull();
        verify(chain).doFilter(request, response);
    }
}
