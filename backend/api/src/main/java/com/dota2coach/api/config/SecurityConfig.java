package com.dota2coach.api.config;

import com.dota2coach.api.security.JsonAuthenticationEntryPoint;
import com.dota2coach.api.security.RateLimitFilter;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * Segurança da API.
 *
 * <p>Limite de requisições por minuto ({@link RateLimitFilter}). Sessão por cookie (HttpOnly, SameSite=Lax via application.yml), CSRF por cookie para o
 * front-end SPA, 401 em JSON e cabeçalhos de segurança. Não há login por senha.
 */
@Configuration
@EnableConfigurationProperties({AppProperties.class, RateLimitProperties.class})
public class SecurityConfig {

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Só existe com servidor web; o comando Raio-X sobe a aplicação sem servidor. */
    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, SecurityContextRepository securityContextRepository, RateLimitProperties limits)
            throws Exception {
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/ping",
                                "/api/v1/auth/steam/login",
                                "/api/v1/auth/steam/callback",
                                "/actuator/health",
                                // Contrato da API, de onde o front gera os tipos. Não expõe dados.
                                "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        // O Dota não tem sessão: o gravador confere o token do GSI no corpo da mensagem.
                        .requestMatchers(HttpMethod.POST, "/gsi").permitAll()
                        // O app de gravação não tem sessão: ele se identifica com o token dele (Bearer).
                        .requestMatchers("/api/v1/gravador/**").permitAll()
                        // A Stripe não tem sessão: o aviso é conferido pela assinatura no cabeçalho.
                        .requestMatchers(HttpMethod.POST, "/api/v1/stripe/webhook").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .securityContext(ctx -> ctx.securityContextRepository(securityContextRepository))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.changeSessionId()))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler)
                        .ignoringRequestMatchers("/gsi", "/api/v1/gravador/**", "/api/v1/stripe/webhook"))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new JsonAuthenticationEntryPoint()))
                .logout(logout -> logout
                        .logoutUrl("/api/v1/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
                        .deleteCookies("SESSION", "JSESSIONID"))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicy.NO_REFERRER)))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .requestCache(cache -> cache.disable())
                .anonymous(Customizer.withDefaults())
                .addFilterAfter(new RateLimitFilter(limits, Clock.systemUTC()), AnonymousAuthenticationFilter.class);
        return http.build();
    }
}
