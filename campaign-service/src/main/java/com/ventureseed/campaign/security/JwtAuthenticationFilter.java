package com.ventureseed.campaign.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.ventureseed.campaign.exception.ApiErrorWriter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtUtil jwtUtil;
    private final ApiErrorWriter apiErrorWriter;

    public JwtAuthenticationFilter(JwtUtil jwtUtil, ApiErrorWriter apiErrorWriter) {
        this.jwtUtil = jwtUtil;
        this.apiErrorWriter = apiErrorWriter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) { chain.doFilter(request, response); return; }
        String token = header.substring(7);
        try {
            if (!jwtUtil.validateToken(token)) { reject(response); return; }
            String email = jwtUtil.extractEmail(token);
            String role = jwtUtil.extractRole(token);
            Long userId = jwtUtil.extractUserId(token);
            if (email == null || role == null || userId == null) { reject(response); return; }
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(email, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
            authentication.setDetails(userId);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);
        } catch (Exception exception) { SecurityContextHolder.clearContext(); reject(response); }
    }
    private void reject(HttpServletResponse response) throws IOException {
        apiErrorWriter.write(response, org.springframework.http.HttpStatus.UNAUTHORIZED,
                "Invalid or expired JWT token");
    }
}
