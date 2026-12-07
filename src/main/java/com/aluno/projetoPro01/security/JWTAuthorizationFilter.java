package com.aluno.projetoPro01.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import com.aluno.projetoPro01.exceptions.ErrorResponse;
import com.aluno.projetoPro01.models.enums.ProfileEnum;

public class JWTAuthorizationFilter extends OncePerRequestFilter {

    private final JWTUtil jwtUtil;
    private final UserDetailsService userDetailsService;

    public JWTAuthorizationFilter(JWTUtil jwtUtil, UserDetailsService userDetailsService) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod())
                && (request.getContextPath() + "/login").equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            try {
                String username = jwtUtil.getUsernameFromToken(token);
                if (username == null) {
                    rejectToken(response);
                    return;
                }
                if (SecurityContextHolder.getContext().getAuthentication() == null) {
                    UserDetails loaded = userDetailsService.loadUserByUsername(username);
                    if (!jwtUtil.validateToken(token, loaded)) {
                        rejectToken(response);
                        return;
                    }

                    UserSpringSecurity effectivePrincipal = (UserSpringSecurity) loaded;
                    ProfileEnum activeProfile = jwtUtil.getActiveProfileFromToken(token);
                    if (activeProfile != null) {
                        if (!effectivePrincipal.getAvailableProfiles().contains(activeProfile)) {
                            rejectToken(response);
                            return;
                        }
                        effectivePrincipal = effectivePrincipal.scopedTo(activeProfile);
                    }

                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        effectivePrincipal,
                        null,
                        effectivePrincipal.getAuthorities()
                    );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            } catch (UsernameNotFoundException e) {
                rejectToken(response);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void rejectToken(HttpServletResponse response) throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(new ErrorResponse(401, "Token JWT inválido ou expirado").toJson());
    }
}
