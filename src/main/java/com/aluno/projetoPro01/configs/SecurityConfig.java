package com.aluno.projetoPro01.configs;

import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.aluno.projetoPro01.security.JWTAuthenticationFilter;
import com.aluno.projetoPro01.security.JWTAuthorizationFilter;
import com.aluno.projetoPro01.security.JWTUtil;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private static final String[] PUBLIC_MATCHERS = {
        "/",
        "/index.html",
        "/login.html",
        "/signup.html",
        "/home.html",
        "/post.html",
        "/noticias.html",
        "/comunidades.html",
        "/comunidade.html",
        "/gamejams.html",
        "/gamejam.html",
        "/ofertas.html",
        "/recomendados.html",
        "/favoritos.html",
        "/notificacoes.html",
        "/perfil.html",
        "/dashboard.html",
        "/styles.css",
        "/script.js",
        "/css/**",
        "/js/**",
        "/assets/**",
        "/test_login_postman.html",
        "/Odysplay_Postman_Collection.json",
        "/Odysplay_Postman_Environment.json",
        "/favicon.ico"
    };

    private static final String[] PUBLIC_MATCHERS_POST = {
        "/user",
        "/users",
        "/login",
        "/auth/register",
        "/auth/logout"
    };

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            AuthenticationManager authenticationManager,
            JWTUtil jwtUtil,
            UserDetailsService userDetailsService) throws Exception {

        JWTAuthenticationFilter jwtAuthFilter = new JWTAuthenticationFilter(authenticationManager, jwtUtil);
        JWTAuthorizationFilter jwtAuthzFilter = new JWTAuthorizationFilter(jwtUtil, userDetailsService);

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authz -> authz
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, PUBLIC_MATCHERS_POST).permitAll()
                .requestMatchers(HttpMethod.GET, "/erro").permitAll()
                .requestMatchers(HttpMethod.GET, "/user", "/users").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/game", "/games").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.PUT, "/game/*", "/games/*").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.DELETE, "/game/*", "/games/*").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.POST, "/game/*/inscrever", "/games/*/inscrever").hasRole("DEV")
                .requestMatchers(HttpMethod.DELETE, "/game/*/inscrever", "/games/*/inscrever").hasRole("DEV")
                .requestMatchers(HttpMethod.POST, "/oferta", "/ofertas").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.PUT, "/oferta/*", "/ofertas/*").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.DELETE, "/oferta/*", "/ofertas/*").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.GET, "/oferta/*/candidaturas", "/ofertas/*/candidaturas").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.PATCH, "/oferta/candidatura/*/status", "/ofertas/candidatura/*/status").hasAnyRole("ADMIN", "EMPRESA")
                .requestMatchers(HttpMethod.POST, "/oferta/*/candidatar", "/ofertas/*/candidatar").hasRole("DEV")
                .requestMatchers(HttpMethod.POST, "/projeto", "/projetos").hasAnyRole("ADMIN", "DEV")
                .requestMatchers(HttpMethod.DELETE, "/projeto/*", "/projetos/*").hasAnyRole("ADMIN", "DEV")
                .requestMatchers(PUBLIC_MATCHERS).permitAll()
                .anyRequest().authenticated()
            )
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(org.springframework.http.HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    com.aluno.projetoPro01.exceptions.ErrorResponse error =
                            new com.aluno.projetoPro01.exceptions.ErrorResponse(401, "Acesso não autorizado: token JWT ausente, inválido ou expirado.");
                    response.getWriter().write(error.toJson());
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(org.springframework.http.HttpStatus.FORBIDDEN.value());
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    com.aluno.projetoPro01.exceptions.ErrorResponse error =
                            new com.aluno.projetoPro01.exceptions.ErrorResponse(403, "Acesso negado: você não possui permissão para acessar este recurso.");
                    response.getWriter().write(error.toJson());
                })
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .addFilterAt(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtAuthzFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.applyPermitDefaultValues();
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:8080",
                "http://127.0.0.1:8080",
                "http://localhost:5500",
                "http://127.0.0.1:5500"));
        configuration.setAllowedMethods(Arrays.asList("POST", "GET", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setExposedHeaders(Arrays.asList("Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration authConfig)
            throws Exception {
        return authConfig.getAuthenticationManager();
    }
}
