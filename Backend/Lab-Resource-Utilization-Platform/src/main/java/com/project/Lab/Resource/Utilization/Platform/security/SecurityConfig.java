package com.project.Lab.Resource.Utilization.Platform.security;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final List<String> origins;
    public SecurityConfig(JwtAuthenticationFilter filter,
            @Value("${labgrid.cors.allowed-origins}") String origins) {
        this.jwtAuthenticationFilter = filter;
        this.origins = Arrays.stream(origins.split(",")).map(String::trim)
                .filter(s -> !s.isBlank() && !s.contains("*")).toList();
    }
    @Bean public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization","Content-Type","Accept","Origin","X-Requested-With"));
        cors.setExposedHeaders(List.of("Authorization","Content-Disposition"));
        cors.setAllowCredentials(false);
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
    @Bean public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.cors(c -> c.configurationSource(corsConfigurationSource()))
            .csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint((request,response,ex) -> response.sendError(401))
                .accessDeniedHandler((request,response,ex) -> response.sendError(403)))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.OPTIONS,"/**").permitAll()
                .requestMatchers("/ws/**").permitAll() // STOMP CONNECT and SUBSCRIBE checked separately
                .requestMatchers(HttpMethod.GET,"/api/health","/api/ready","/api/auth/test").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/auth/login","/api/auth/register","/api/auth/register-role","/api/auth/google").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/institutions").permitAll()
                .requestMatchers("/api/researcher/**").hasRole("RESEARCHER")
                .requestMatchers("/api/student/**").hasRole("STUDENT")
                .requestMatchers("/api/lab-technician/**").hasRole("LAB_TECHNICIAN")
                .requestMatchers("/api/lab-manager/**").hasRole("LAB_MANAGER")
                .requestMatchers("/api/department-head/**").hasRole("DEPARTMENT_HEAD")
                .requestMatchers("/api/institution-admin/**").hasRole("INSTITUTION_ADMIN")
                .requestMatchers("/api/system-admin/**").hasRole("SYSTEM_ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/billing/**","/api/cost-allocations/**")
                    .hasAnyRole("DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN")
                .requestMatchers("/api/billing/**","/api/cost-allocations/**")
                    .hasAnyRole("INSTITUTION_ADMIN","SYSTEM_ADMIN")
                .requestMatchers("/api/reports/**").hasAnyRole("LAB_MANAGER","DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN")
                .requestMatchers("/api/maintenance/**").hasAnyRole("LAB_TECHNICIAN","LAB_MANAGER","DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN")
                .requestMatchers(HttpMethod.POST,"/api/utilization/**").hasAnyRole("LAB_TECHNICIAN","LAB_MANAGER","SYSTEM_ADMIN")
                .requestMatchers(HttpMethod.PUT,"/api/utilization/**").hasAnyRole("LAB_TECHNICIAN","LAB_MANAGER","SYSTEM_ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/utilization/usage/**","/api/utilization/usage")
                    .hasAnyRole("LAB_TECHNICIAN","LAB_MANAGER","DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN")
                .requestMatchers("/api/resource-sharing/**").hasAnyRole("DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN")
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthenticationFilter,UsernamePasswordAuthenticationFilter.class)
            .formLogin(f -> f.disable()).httpBasic(b -> b.disable()).build();
    }
}
