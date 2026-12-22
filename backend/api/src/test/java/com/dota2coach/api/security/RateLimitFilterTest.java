package com.dota2coach.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.api.config.RateLimitProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class RateLimitFilterTest {

    private final RateLimitFilter filter = new RateLimitFilter(new RateLimitProperties(true, 3, 2, 1),
            Clock.fixed(Instant.parse("2026-12-22T14:00:10Z"), ZoneOffset.UTC));

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private int call(String uri, String ip) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }

    @Test
    void semLoginContaPorIp() throws Exception {
        assertThat(call("/api/v1/ping", "1.1.1.1")).isEqualTo(200);
        assertThat(call("/api/v1/ping", "1.1.1.1")).isEqualTo(200);
        assertThat(call("/api/v1/ping", "1.1.1.1")).isEqualTo(429);
        assertThat(call("/api/v1/ping", "2.2.2.2")).isEqualTo(200);
    }

    @Test
    void loginTemLimiteProprio() throws Exception {
        assertThat(call("/api/v1/auth/steam/login", "1.1.1.1")).isEqualTo(200);
        assertThat(call("/api/v1/auth/steam/login", "1.1.1.1")).isEqualTo(429);
    }

    @Test
    void comLoginContaPorContaEDizQuandoTentarDeNovo() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(76561197995105072L), null, List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
        for (int i = 0; i < 3; i++) {
            assertThat(call("/api/v1/me", "10.0.0." + i)).isEqualTo(200);
        }
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("50");
        assertThat(response.getContentAsString()).contains("TOO_MANY_REQUESTS");
    }

    @Test
    void foraDaApiNaoConta() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(call("/gsi", "1.1.1.1")).isEqualTo(200);
        }
    }
}
