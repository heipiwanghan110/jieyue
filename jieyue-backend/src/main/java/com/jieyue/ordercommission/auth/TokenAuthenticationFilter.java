package com.jieyue.ordercommission.auth;



import jakarta.servlet.FilterChain;

import jakarta.servlet.ServletException;

import jakarta.servlet.http.HttpServletRequest;

import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;

import org.springframework.web.filter.OncePerRequestFilter;



import java.io.IOException;

import java.util.List;



@Component

public class TokenAuthenticationFilter extends OncePerRequestFilter {



    private static final Logger log = LoggerFactory.getLogger(TokenAuthenticationFilter.class);



    private final AuthService authService;



    public TokenAuthenticationFilter(AuthService authService) {

        this.authService = authService;

    }



    @Override

    protected void doFilterInternal(

            HttpServletRequest request,

            HttpServletResponse response,

            FilterChain filterChain

    ) throws ServletException, IOException {

        boolean debugImport = request.getRequestURI() != null

                && (request.getRequestURI().contains("/api/skus/import")

                || request.getRequestURI().contains("/api/orders/import"));

        String token = resolveToken(request);

        if (token != null) {

            var resolvedUser = authService.resolveUserByToken(token);

            if (resolvedUser.isPresent()) {

                var user = resolvedUser.get();

                var authentication = new UsernamePasswordAuthenticationToken(

                        user,

                        token,

                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))

                );

                SecurityContextHolder.getContext().setAuthentication(authentication);

                if (debugImport) {

                    log.info("import auth ok: user={}, uri={}", user.getUsername(), request.getRequestURI());

                }

            } else if (debugImport) {

                log.warn("import auth failed: token not found or user disabled, tokenPrefix={}",

                        token.length() > 8 ? token.substring(0, 8) : token);

            }

        } else if (debugImport) {

            log.warn("import auth failed: missing token, uri={}", request.getRequestURI());

        }



        filterChain.doFilter(request, response);

    }



    static String resolveToken(HttpServletRequest request) {

        String authorization = request.getHeader("Authorization");

        if (authorization != null && authorization.startsWith("Bearer ")) {

            String token = authorization.substring("Bearer ".length()).trim();

            if (!token.isEmpty()) {

                return token;

            }

        }

        String headerToken = request.getHeader("X-Auth-Token");

        if (headerToken != null && !headerToken.isBlank()) {

            return headerToken.trim();

        }

        String queryToken = request.getParameter("access_token");

        if (queryToken != null && !queryToken.isBlank()) {

            return queryToken.trim();

        }

        return null;

    }

}

