package com.project.lms.infrastructure.security;

import com.project.lms.modules.user.domain.User;
import com.project.lms.shared.constants.SecurityConstants;
import com.project.lms.shared.enums.TokenType;
import com.project.lms.modules.auth.infrastructure.JwtTokenUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.server.PathContainer;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
@Log4j2
public class JwtRequestFilter extends OncePerRequestFilter {

    @NonNull
    private final JwtTokenUtils jwtTokenUtil;
    @NonNull
    private final UserDetailsService userDetailsService;

    private final PathPatternParser pathPatternParser = new PathPatternParser();
    private final List<PathPattern> bypassPatterns = Arrays.stream(SecurityConstants.BYPASS_ENDPOINTS)
            .map(pathPatternParser::parse)
            .toList();
            
    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        if (isBypassRequest(request)) {
            log.debug("Bypassing authentication for request: {}", request.getRequestURI());
            filterChain.doFilter(request, response);
            return;
        }

        final String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or invalid Authorization header for request: {}", request.getRequestURI());
            sendErrorResponse(response, "Missing or invalid Authorization header");
            return;
        }

        final String token = authHeader.substring(7);
        String email;
        try {
            email = jwtTokenUtil.extractEmail(token, TokenType.ACCESS_TOKEN);
        } catch (Exception e) {
            log.warn("Failed to extract email from token: {}", e.getMessage());
            sendErrorResponse(response, "Invalid token");
            return;
        }

        if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            if (!jwtTokenUtil.validateToken(token, (User) userDetails, TokenType.ACCESS_TOKEN)) {
                log.warn("Token validation failed for email: {}", email);
                sendErrorResponse(response, "Invalid token");
                return;
            }

            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    token, // Pass token as credentials
                    userDetails.getAuthorities()
            );
            SecurityContextHolder.getContext().setAuthentication(authToken);
            log.debug("Authentication successful for email: {}", email);
        }

        filterChain.doFilter(request, response);
    }

    private boolean isBypassRequest(HttpServletRequest request) {
        PathContainer requestPath = PathContainer.parsePath(request.getRequestURI());
        return bypassPatterns.stream().anyMatch(pattern -> pattern.matches(requestPath));
    }

    private void sendErrorResponse(HttpServletResponse response, String message) throws IOException {
        response.setContentType("application/json");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write(String.format("{\"error\": \"Unauthorized\", \"message\": \"%s\"}", message));
    }

}
