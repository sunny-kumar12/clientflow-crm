package com.clientflow.crm.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .authorizeHttpRequests(auth -> auth

                        // Public resources
                        .requestMatchers(
                                "/login",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/favicon.ico"
                        ).permitAll()

                        // Only ADMIN can archive customers
                        .requestMatchers(
                                HttpMethod.POST,
                                "/customers/*/archive"
                        ).hasRole("ADMIN")

                        // Only ADMIN can archive leads
                        .requestMatchers(
                                HttpMethod.POST,
                                "/leads/*/archive"
                        ).hasRole("ADMIN")

                        // Dashboard and customer management
                        .requestMatchers(
                                "/dashboard",
                                "/customers",
                                "/customers/**"
                        ).hasAnyRole("ADMIN", "SALES")

                        // Lead management
                        .requestMatchers(
                                "/leads",
                                "/leads/**"
                        ).hasAnyRole("ADMIN", "SALES")

                        // Sales pipeline
                        .requestMatchers(
                                "/pipeline",
                                "/pipeline/**"
                        ).hasAnyRole("ADMIN", "SALES")

                        // Interactions
                        .requestMatchers(
                                "/interactions",
                                "/interactions/**"
                        ).hasAnyRole("ADMIN", "SALES")

                        // Follow-up tasks
                        .requestMatchers(
                                "/tasks",
                                "/tasks/**"
                        ).hasAnyRole("ADMIN", "SALES")

                        // Reports
                        .requestMatchers(
                                "/reports",
                                "/reports/**"
                        ).hasAnyRole("ADMIN", "SALES")

                        // Settings
                        .requestMatchers(
                                "/settings",
                                "/settings/**"
                        ).hasAnyRole("ADMIN", "SALES")

                        // All other routes require authentication
                        .anyRequest().authenticated()
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .failureUrl("/login?error")
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }
}