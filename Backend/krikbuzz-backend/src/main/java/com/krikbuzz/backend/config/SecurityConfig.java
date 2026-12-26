
package com.krikbuzz.backend.config;

import java.time.Instant;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import com.krikbuzz.backend.security.JwtAuthenticationFilter;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtAuthenticationFilter;

        public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
                this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http,
                        CorsConfigurationSource corsConfigurationSource) throws Exception {

                http
                                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                                .csrf(csrf -> csrf.disable())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .exceptionHandling(ex -> ex
                                                .authenticationEntryPoint((request, response, authException) -> {
                                                        response.setStatus(HttpStatus.UNAUTHORIZED.value());
                                                        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                                        response.getWriter().write(
                                                                        "{\"timestamp\":\"" + Instant.now()
                                                                                        + "\",\"status\":401,"
                                                                                        + "\"error\":\"Unauthorized\","
                                                                                        + "\"message\":\"Authentication required\","
                                                                                        + "\"path\":\"" + request.getRequestURI() + "\"}");
                                                })
                                                .accessDeniedHandler((request, response, accessDeniedException) -> {
                                                        response.setStatus(HttpStatus.FORBIDDEN.value());
                                                        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                                        response.getWriter().write(
                                                                        "{\"timestamp\":\"" + Instant.now()
                                                                                        + "\",\"status\":403,"
                                                                                        + "\"error\":\"Forbidden\","
                                                                                        + "\"message\":\"You do not have permission to access this resource\","
                                                                                        + "\"path\":\"" + request.getRequestURI() + "\"}");
                                                }))
                                .authorizeHttpRequests(auth -> auth
                                                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                .requestMatchers(HttpMethod.POST, "/api/matches/*/simulate")
                                                .hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.POST, "/api/matches/*/predictions")
                                                .hasRole("FAN")
                                                .requestMatchers(HttpMethod.POST, "/api/matches/*/chat")
                                                .hasAnyRole("FAN", "ADMIN")
                                                .requestMatchers(
                                                                "/error",
                                                                "/api/health",
                                                                "/api/auth/signup",
                                                                "/api/auth/login",
                                                                "/ws",
                                                                "/ws/**",
                                                                "/api/matches",
                                                                "/api/matches/*/balls",
                                                                "/api/matches/*/scoreboard",
                                                                "/api/matches/*/leaderboard",
                                                                "/api/matches/*/summaries",
                                                                "/api/matches/*/ask")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/matches/*/chat")
                                                .permitAll()
                                                .anyRequest().authenticated())
                                .httpBasic(httpBasic -> httpBasic.disable())
                                .formLogin(form -> form.disable())
                                .addFilterBefore(
                                                jwtAuthenticationFilter,
                                                UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }
}
