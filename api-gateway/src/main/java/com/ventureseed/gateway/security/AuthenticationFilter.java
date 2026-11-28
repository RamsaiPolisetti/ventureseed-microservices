package com.ventureseed.gateway.security;

import com.ventureseed.gateway.exception.ApiErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class AuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ApiErrorWriter apiErrorWriter;

    // Public endpoints that do not require JWT authentication
    private static final Set<String> PUBLIC_ENDPOINTS = Set.of(
            "/api/auth/register",
            "/api/auth/login",
            "/eureka",
            "/actuator");

    public AuthenticationFilter(JwtUtil jwtUtil, ApiErrorWriter apiErrorWriter) {
        this.jwtUtil = jwtUtil;
        this.apiErrorWriter = apiErrorWriter;
    }

    @Override
    protected void doFilterInternal(
            @org.springframework.lang.NonNull HttpServletRequest request,
            @org.springframework.lang.NonNull HttpServletResponse response,
            @org.springframework.lang.NonNull FilterChain filterChain)
            throws ServletException, IOException {

        // Allow CORS pre-flight requests to pass through
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();

        // If route requires authentication
        if (isSecured(path)) {
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                sendUnauthorizedError(response, "Missing or invalid Authorization header");
                return;
            }

            String token = authHeader.substring(7);

            if (!jwtUtil.validateToken(token)) {
                sendUnauthorizedError(response, "Invalid or expired JWT token");
                return;
            }

            // Extract claims to forward downstream to microservices
            String userEmail = jwtUtil.extractEmail(token);
            String userRole = jwtUtil.extractRole(token);
            Long userId = jwtUtil.extractUserId(token);

            if (userEmail == null || userRole == null || userId == null) {
                sendUnauthorizedError(response, "JWT token is missing required claims");
                return;
            }

            HeaderMapRequestWrapper requestWrapper = new HeaderMapRequestWrapper(request);
            if (userEmail != null) {
                requestWrapper.addHeader("X-User-Email", userEmail);
            }
            if (userRole != null) {
                requestWrapper.addHeader("X-User-Role", userRole);
            }
            requestWrapper.addHeader("X-User-Id", userId.toString());

            filterChain.doFilter(requestWrapper, response);
            return;
        }

        // Public endpoint, proceed without validation
        filterChain.doFilter(request, response);
    }

    private boolean isSecured(String path) {
        // Static frontend assets and actuator endpoints are public. Every API endpoint
        // except registration and login requires a valid JWT.
        return path.startsWith("/api/") && !PUBLIC_ENDPOINTS.contains(path);
    }

    private void sendUnauthorizedError(HttpServletResponse response, String message) throws IOException {
        apiErrorWriter.write(response, HttpStatus.UNAUTHORIZED, message);
    }
}
