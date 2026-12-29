package com.stockscreener.api.config;

import com.stockscreener.api.security.CsrfProtectionFilter;
import com.stockscreener.api.security.OriginValidationFilter;
import com.stockscreener.api.security.ProblemResponseWriter;
import com.stockscreener.api.security.SessionAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            OriginValidationFilter originFilter,
            SessionAuthenticationFilter sessionFilter,
            CsrfProtectionFilter csrfFilter) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(
                                "/api/auth/register",
                                "/api/auth/confirm-registration",
                                "/api/auth/resend-confirmation",
                                "/api/auth/sign-in",
                                "/api/auth/sign-in/totp",
                                "/api/auth/password-reset",
                                "/api/auth/password-reset/confirm")
                        .permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, exception) ->
                        ProblemResponseWriter.write(response, 401, "AUTHENTICATION_REQUIRED", "Sign in to continue.")))
                .addFilterBefore(originFilter, AnonymousAuthenticationFilter.class)
                .addFilterAfter(sessionFilter, OriginValidationFilter.class)
                .addFilterAfter(csrfFilter, SessionAuthenticationFilter.class)
                .build();
    }
}
