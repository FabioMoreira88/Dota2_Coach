package com.dota2coach.api.security;

import com.dota2coach.api.config.RateLimitProperties;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limite de requisições por minuto: por conta quando há login, por IP quando não há, e mais apertado no login. Passou
 * do limite, a API responde 429 em JSON com {@code Retry-After}. A contagem fica em memória, por janela de um minuto.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final String LOGIN = "/api/v1/auth/";

    private final RateLimitProperties properties;
    private final Clock clock;
    private final Cache<String, AtomicInteger> counters =
            Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(2)).maximumSize(200_000).build();

    public RateLimitFilter(RateLimitProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.enabled() || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long minute = clock.millis() / 60_000;
        String key;
        int limit;
        if (request.getRequestURI().startsWith(LOGIN)) {
            key = "login:" + request.getRemoteAddr();
            limit = properties.loginPorIp();
        } else if (accountOf(SecurityContextHolder.getContext().getAuthentication()) instanceof String account) {
            key = "conta:" + account;
            limit = properties.porConta();
        } else {
            key = "ip:" + request.getRemoteAddr();
            limit = properties.porIp();
        }
        int count = counters.get(key + ":" + minute, k -> new AtomicInteger()).incrementAndGet();
        if (count > limit) {
            if (count == limit + 1) {
                log.warn("Limite de requisições: {} passou de {} por minuto.", key, limit);
            }
            long retryAfter = 60 - (clock.millis() / 1000) % 60;
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(
                    "{\"code\":\"TOO_MANY_REQUESTS\",\"message\":\"Muitas requisições. Espere um minuto e tente de novo.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static String accountOf(Authentication auth) {
        return auth != null && auth.getPrincipal() instanceof SteamPrincipal p ? p.getName() : null;
    }
}
