
package com.example.menu.identity.infrastructure.security;

import com.example.menu.identity.application.AuthorizeTokenUseCase;
import com.example.menu.identity.domain.PermissionRepository;
import com.example.menu.shared.error.ErrorCode;
import com.example.menu.shared.error.ProblemWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Map;

/** Defines the stateless access rules of the API. */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfig {

    private static final Map<String, String> MASTER_RESOURCES = Map.of(
            "establishments", "configuration.establishments",
            "emission-points", "configuration.emission_points",
            "pos-terminals", "configuration.pos_terminals",
            "warehouses", "configuration.warehouses",
            "sri-document-sequences", "configuration.sequences",
            "document-sequences", "configuration.sequences"
    );

    @Bean
    public AuthorizeTokenUseCase authorizeTokenUseCase(
            PermissionRepository permissions
    ) {
        return new AuthorizeTokenUseCase(permissions);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JweTokenService tokenService,
            AuthorizeTokenUseCase authorizeToken
    ) throws Exception {

        TokenAuthenticationFilter tokenFilter =
                new TokenAuthenticationFilter(
                        tokenService,
                        authorizeToken
                );

        http
                .cors(Customizer.withDefaults())

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .logout(logout -> logout.disable())

                .requestCache(cache -> cache.disable())

                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(
                                (request, response, exception) -> {
                                    response.setHeader(
                                            "WWW-Authenticate", "Bearer"
                                    );

                                    ProblemWriter.write(
                                            request,
                                            response,
                                            ErrorCode.UNAUTHORIZED,
                                            "Authentication required"
                                    );
                                }
                        )
                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        ProblemWriter.write(
                                                request,
                                                response,
                                                ErrorCode.FORBIDDEN,
                                                "Access denied"
                                        )
                        )
                )

                .authorizeHttpRequests(auth -> {

                    auth.requestMatchers(
                            "/swagger-ui/**",
                            "/swagger-ui.html",
                            "/v3/api-docs/**"
                    ).permitAll();

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/v1/session"
                    ).authenticated();

                    MASTER_RESOURCES.forEach((resource, permission) -> {

                        String path = "/api/v1/" + resource;

                        auth.requestMatchers(
                                HttpMethod.GET,
                                path,
                                path + "/*"
                        ).hasAuthority(permission + ".read");

                        auth.requestMatchers(
                                HttpMethod.POST,
                                path
                        ).hasAuthority(permission + ".create");

                        auth.requestMatchers(
                                HttpMethod.PUT,
                                path + "/*"
                        ).hasAuthority(permission + ".update");

                        if (permission.equals("configuration.sequences")) {

                            auth.requestMatchers(
                                    HttpMethod.PATCH,
                                    path + "/*/adjust"
                            ).hasAuthority(permission + ".adjust");

                            if (resource.equals("document-sequences")) {
                                auth.requestMatchers(
                                        HttpMethod.PATCH,
                                        path + "/*/status"
                                ).hasAuthority(permission + ".update");
                            }

                        } else {

                            auth.requestMatchers(
                                    HttpMethod.DELETE,
                                    path + "/*"
                            ).hasAuthority(permission + ".delete");

                            auth.requestMatchers(
                                    HttpMethod.PATCH,
                                    path + "/*/status"
                            ).hasAuthority(permission + ".update");
                        }
                    });

                    auth.anyRequest().denyAll();
                })

                .addFilterBefore(
                        tokenFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
