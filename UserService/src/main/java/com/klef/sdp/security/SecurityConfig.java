package com.klef.sdp.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.klef.sdp.exception.AuthenticationRequiredEntryPoint;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtFilter jwtFilter,
            AuthenticationRequiredEntryPoint authenticationRequired)
            throws Exception {

        http

            .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                authenticationRequired
            ))

            .csrf(csrf ->
                    csrf.disable()
            )

            .formLogin(form ->
                    form.disable()
            )

            .httpBasic(httpBasic ->
                    httpBasic.disable()
            )

            .sessionManagement(session ->
                    session.sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS
                    )
            )

            .authorizeHttpRequests(auth ->
                    auth

                        .requestMatchers(
                                "/",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/users/register",
                                "/users/login"
                        )
                        .permitAll()

                        .anyRequest()
                        .authenticated()
            )

            .addFilterBefore(
                    jwtFilter,
                    UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}
