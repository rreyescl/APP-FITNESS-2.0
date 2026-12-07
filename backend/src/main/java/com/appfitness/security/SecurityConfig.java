package com.appfitness.security;

import com.appfitness.common.AppProperties;
import com.appfitness.common.CorrelationFilter;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Argon2id con parámetros mínimos de OWASP (19 MiB, 2 iteraciones, 1 hilo). Se calibran al hardware de destino (pendiente en ADR-T10). */
    @Bean
    PasswordEncoder passwordEncoder() {
        Map<String, PasswordEncoder> encoders = new HashMap<>();
        encoders.put("argon2id", new Argon2PasswordEncoder(16, 32, 1, 19456, 2));
        encoders.put("bcrypt", new BCryptPasswordEncoder());
        DelegatingPasswordEncoder delegating = new DelegatingPasswordEncoder("argon2id", encoders);
        return delegating;
    }

    /** Cookie de sesión: HttpOnly, SameSite Lax, Secure salvo en el perfil local (ADR-T10, ADR-T07). */
    @Bean
    org.springframework.session.web.http.CookieSerializer cookieSerializer(AppProperties props) {
        org.springframework.session.web.http.DefaultCookieSerializer s = new org.springframework.session.web.http.DefaultCookieSerializer();
        s.setCookieName("SESSION");
        s.setUseHttpOnlyCookie(true);
        s.setSameSite("Lax");
        s.setUseSecureCookie(props.session().cookieSecure());
        s.setCookiePath("/");
        return s;
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http, AppProperties props, Clock clock,
                            com.appfitness.identity.PersonDirectory directory,
                            com.appfitness.identity.CredentialStamps stamps) throws Exception {
        CookieCsrfTokenRepository csrfRepo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        http
            .cors(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .requestCache(c -> c.requestCache(new NullRequestCache()))
            .csrf(c -> c.csrfTokenRepository(csrfRepo).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .headers(h -> h
                .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                .referrerPolicy(r -> r.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
            .authorizeHttpRequests(a -> a
                // Lista explícita de endpoints públicos. Todo lo demás exige sesión (denegación por defecto).
                .requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/registrations").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/email-verifications").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/email-verifications/lookups").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/password-recoveries").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/password-recoveries/confirmations").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/sessions").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/invitations/lookups").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/invitations/declinations").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/invitations/registrations").permitAll()
                .requestMatchers("/error").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> problem(res, 401, "unauthenticated"))
                .accessDeniedHandler((req, res, ex) -> problem(res, 403,
                        ex instanceof org.springframework.security.web.csrf.CsrfException ? "csrf_invalid" : "forbidden")))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .addFilterBefore(new CredentialStampFilter(stamps), org.springframework.security.web.access.intercept.AuthorizationFilter.class)
            .addFilterAfter(new ContextAccessFilter(directory), org.springframework.security.web.access.intercept.AuthorizationFilter.class)
            .addFilterBefore(new AbsoluteSessionFilter(props.session().absoluteMax(), clock),
                    org.springframework.security.web.context.SecurityContextHolderFilter.class);
        return http.build();
    }

    private static void problem(HttpServletResponse res, int status, String code) throws java.io.IOException {
        com.appfitness.common.ProblemWriter.write(res, status, code);
    }
}
