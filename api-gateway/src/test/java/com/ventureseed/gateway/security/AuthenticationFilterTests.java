package com.ventureseed.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ventureseed.gateway.exception.ApiErrorWriter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationFilterTests {

    @Test
    void protectedRequestWithoutBearerTokenReturnsStructuredUnauthorizedError() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        AuthenticationFilter filter = new AuthenticationFilter(
                new JwtUtil("VentureSeedTestSecretKeyThatIsLongEnoughForHs256Signing"),
                new ApiErrorWriter(objectMapper));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/campaigns");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(objectMapper.readTree(response.getContentAsString()).get("error").asText())
                .isEqualTo("Unauthorized");
        assertThat(objectMapper.readTree(response.getContentAsString()).get("fields").isObject()).isTrue();
    }
}
