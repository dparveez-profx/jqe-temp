package com.example.csvqueryengine.config;

import com.example.csvqueryengine.model.ApiKey;
import com.example.csvqueryengine.service.ApiKeyService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class ApiKeyAuthFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-API-Key";

    private final String adminApiKey;
    private final ApiKeyService apiKeyService;

    public ApiKeyAuthFilter(String adminApiKey, ApiKeyService apiKeyService) {
        this.adminApiKey = adminApiKey;
        this.apiKeyService = apiKeyService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String apiKey = request.getHeader(API_KEY_HEADER);

        if (apiKey == null || apiKey.isBlank()) {
            writeUnauthorized(response, "Missing API key. Provide header: " + API_KEY_HEADER);
            return;
        }

        if (adminApiKey.equals(apiKey)) {
            var auth = new UsernamePasswordAuthenticationToken(
                    "admin", null,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN"),
                            new SimpleGrantedAuthority("ROLE_USER")));
            SecurityContextHolder.getContext().setAuthentication(auth);
            filterChain.doFilter(request, response);
            return;
        }

        Optional<ApiKey> key = apiKeyService.findByKey(apiKey);
        if (key.isPresent() && key.get().active()) {
            var auth = new UsernamePasswordAuthenticationToken(
                    key.get().owner(), null,
                    List.of(new SimpleGrantedAuthority("ROLE_USER")));
            auth.setDetails(key.get());
            SecurityContextHolder.getContext().setAuthentication(auth);
            filterChain.doFilter(request, response);
            return;
        }

        writeUnauthorized(response, "Invalid or inactive API key");
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
