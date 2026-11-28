package com.ventureseed.campaign.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.ventureseed.campaign.exception.ApiErrorWriter;
import com.ventureseed.campaign.security.JwtAuthenticationFilter;

@Configuration
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtFilter;
    private final ApiErrorWriter apiErrorWriter;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter, ApiErrorWriter apiErrorWriter) {
        this.jwtFilter = jwtFilter;
        this.apiErrorWriter = apiErrorWriter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/campaigns/*/contribution", "/actuator/health").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/campaigns/**").hasAnyRole("CREATOR", "ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, exception) ->
                        apiErrorWriter.write(response, org.springframework.http.HttpStatus.UNAUTHORIZED,
                                "Authentication is required")))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
