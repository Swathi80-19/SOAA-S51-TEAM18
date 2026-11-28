package com.klef.sdp.security;

import java.io.IOException;
import java.util.Collections;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import com.klef.sdp.exception.AuthenticationRequiredEntryPoint;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final AuthenticationRequiredEntryPoint authenticationRequired;

    public JwtFilter(JwtUtil jwtUtil, AuthenticationRequiredEntryPoint authenticationRequired) {
        this.jwtUtil = jwtUtil;
        this.authenticationRequired = authenticationRequired;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        if (authorizationHeader != null &&
                authorizationHeader.startsWith("Bearer ")) {

            String token =
                    authorizationHeader.substring(7);

            try {

                if (jwtUtil.validateToken(token)) {

                    String email =
                            jwtUtil.extractEmail(token);

                    String role =
                            jwtUtil.extractRole(token);

                    if (role != null &&
                            !role.trim().isEmpty()) {

                        UsernamePasswordAuthenticationToken
                                authentication =
                                new UsernamePasswordAuthenticationToken(
                                        email,
                                        null,
                                        Collections.singletonList(
                                                new SimpleGrantedAuthority(
                                                        "ROLE_" + role
                                                )
                                        )
                                );

                        SecurityContextHolder
                                .getContext()
                                .setAuthentication(
                                        authentication
                                );
                    }
                }

            } catch (Exception e) {

                SecurityContextHolder
                        .clearContext();

                authenticationRequired.commence(request, response,
                        new BadCredentialsException("Invalid bearer token", e));

                return;
            }
        }

        filterChain.doFilter(
                request,
                response
        );
    }
}
