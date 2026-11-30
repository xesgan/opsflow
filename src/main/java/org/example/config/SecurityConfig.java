package org.example.config;

import org.example.security.SecurityAccessDeniedHandler;
import org.example.security.SecurityAuthenticationEntryPoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityAuthenticationEntryPoint authenticationEntryPoint,
            SecurityAccessDeniedHandler accessDeniedHandler,
            @Value("${opsflow.docs.enabled:false}") boolean docsEnabled
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .authorizeHttpRequests(auth -> {

                    if (docsEnabled) {
                        auth.requestMatchers(HttpMethod.GET,
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml"
                        ).permitAll();
                    }

                    auth
                            // NUEVO: Actuator
                            .requestMatchers(HttpMethod.GET,
                                    "/actuator/health",
                                    "/actuator/health/liveness",
                                    "/actuator/health/readiness")
                            .permitAll()

                            .requestMatchers(HttpMethod.POST,
                                    "/api/auth/login").permitAll()

                            .requestMatchers(HttpMethod.GET,
                                    "/api/work-orders",
                                    "/api/work-orders/*")
                            .hasAnyRole("USER", "SUPERVISOR", "ADMIN")

                            .requestMatchers(HttpMethod.POST,
                                    "/api/work-orders")
                            .hasAnyRole("USER", "SUPERVISOR", "ADMIN")

                            .requestMatchers(HttpMethod.PATCH,
                                    "/api/work-orders/*/inprogress",
                                    "/api/work-orders/*/resolve")
                            .hasAnyRole("USER", "SUPERVISOR", "ADMIN")

                            .requestMatchers(HttpMethod.PATCH,
                                    "/api/work-orders/*/assignment",
                                    "/api/work-orders/*/close",
                                    "/api/work-orders/*/cancel",
                                    "/api/work-orders/*/reopen")
                            .hasAnyRole("SUPERVISOR", "ADMIN")

                            .anyRequest().denyAll();
                })

                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                ))
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter);

        return authenticationConverter;
    }
}