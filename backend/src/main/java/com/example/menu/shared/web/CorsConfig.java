package com.example.menu.shared.web;

import com.example.menu.shared.config.AppProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;
import java.util.List;

/**
 * Configures CORS from {@code app.cors.origins} and registers the filter before tenancy/auth filters
 * so preflight requests and error responses carry proper CORS headers.
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfig {

    public static final int CORS_FILTER_ORDER = Ordered.HIGHEST_PRECEDENCE + 20;

    @Bean
    FilterRegistrationBean<CorsFilter> corsFilterRegistration(AppProperties properties) {
        List<String> allowedOrigins = parseOrigins(properties.cors() != null ? properties.cors().origins() : null);

        CorsConfiguration config = new CorsConfiguration();
        if (!allowedOrigins.isEmpty()) {
            config.setAllowedOrigins(allowedOrigins);
            config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
            config.setAllowedHeaders(List.of(
                    "Authorization",
                    "Content-Type",
                    "Accept",
                    TraceContext.HEADER));
            config.setExposedHeaders(List.of(TraceContext.HEADER, "Retry-After"));
            config.setAllowCredentials(false);
            config.setMaxAge(3600L);
        }

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);

        FilterRegistrationBean<CorsFilter> registration = new FilterRegistrationBean<>(new CorsFilter(source));
        registration.setOrder(CORS_FILTER_ORDER);
        registration.addUrlPatterns("/api/*");
        return registration;
    }

    static List<String> parseOrigins(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
