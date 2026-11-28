
package com.ventureseed.auth.security;

import com.ventureseed.auth.exception.ApiErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ApiErrorWriter apiErrorWriter;

    public JwtAuthenticationFilter(JwtUtil jwtUtil, ApiErrorWriter apiErrorWriter) {
        this.jwtUtil = jwtUtil;
        this.apiErrorWriter = apiErrorWriter;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        // No token: let Spring Security decide whether
        // the requested endpoint requires authentication.
        if (authorizationHeader == null ||
                !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7);
        try {
            // Reject invalid, modified, or expired tokens.
            if (!jwtUtil.validateToken(token)) {
                rejectToken(response);
                return;
            }

            String email = jwtUtil.extractEmail(token);
            String role = jwtUtil.extractRole(token);
            Long userId = jwtUtil.extractUserId(token);

            if (email == null || role == null || userId == null) {
                rejectToken(response);
                return;
            }

            List<SimpleGrantedAuthority> authorities =
                    Collections.singletonList(
                            new SimpleGrantedAuthority("ROLE_" + role)
                    );

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            email,
                            null,
                            authorities
                    );
            authentication.setDetails(userId);

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

        } catch (Exception e) {
            SecurityContextHolder.clearContext();
            rejectToken(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void rejectToken(HttpServletResponse response)
            throws IOException {

        SecurityContextHolder.clearContext();

        apiErrorWriter.write(response, org.springframework.http.HttpStatus.UNAUTHORIZED,
                "Invalid or expired JWT token");
    }
}
