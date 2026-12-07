package com.aluno.projetoPro01.security;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.aluno.projetoPro01.exceptions.ErrorResponse;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JWTAuthenticationFilter extends UsernamePasswordAuthenticationFilter {

    private final AuthenticationManager authenticationManager;
    private final JWTUtil jwtUtil;
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public JWTAuthenticationFilter(AuthenticationManager authenticationManager, JWTUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        setFilterProcessesUrl("/login");
    }

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response)
            throws AuthenticationException {
        try {
            LoginRequest loginRequest = mapper.readValue(request.getInputStream(), LoginRequest.class);

            if (loginRequest == null) {
                throw new BadCredentialsException("Credenciais ausentes");
            }

            String login = (loginRequest.getUsername() != null && !loginRequest.getUsername().isBlank())
                    ? loginRequest.getUsername().trim()
                    : (loginRequest.getEmail() != null ? loginRequest.getEmail().trim() : null);

            if (login == null || login.isBlank() || loginRequest.getPassword() == null) {
                throw new BadCredentialsException("Login e senha são obrigatórios");
            }

            request.setAttribute("requestedProfile", loginRequest.getProfile());

            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                login,
                loginRequest.getPassword(),
                new ArrayList<>()
            );
            return authenticationManager.authenticate(authToken);
        } catch (AuthenticationException e) {
            throw e;
        } catch (Exception e) {
            throw new BadCredentialsException("Credenciais inválidas: erro ao processar requisição de login", e);
        }
    }

    public static class LoginRequest {
        private String username;
        private String email;
        private String password;
        private String profile;

        public LoginRequest() {}

        public LoginRequest(String username, String email, String password) {
            this.username = username;
            this.email = email;
            this.password = password;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getProfile() { return profile; }
        public void setProfile(String profile) { this.profile = profile; }
    }

    @Override
    protected void successfulAuthentication(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain,
            Authentication authResult) throws IOException, ServletException {

        UserSpringSecurity user = (UserSpringSecurity) authResult.getPrincipal();
        String requestedProfileStr = (String) request.getAttribute("requestedProfile");
        ProfileEnum activeProfile = null;

        if (requestedProfileStr != null && !requestedProfileStr.isBlank()) {
            try {
                ProfileEnum requested = ProfileEnum.fromNameOrRole(requestedProfileStr);
                if (!user.getAvailableProfiles().contains(requested)) {
                    response.setStatus(HttpStatus.FORBIDDEN.value());
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    ErrorResponse err = new ErrorResponse(403,
                            "Esta conta não possui o perfil " + requested.name() + " cadastrado.");
                    response.getWriter().write(err.toJson());
                    return;
                }
                activeProfile = requested;
            } catch (IllegalArgumentException ex) {
                response.setStatus(HttpStatus.BAD_REQUEST.value());
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                ErrorResponse err = new ErrorResponse(400, ex.getMessage());
                response.getWriter().write(err.toJson());
                return;
            }
        }

        String token = jwtUtil.generateToken(user, activeProfile);
        response.addHeader("Authorization", "Bearer " + token);
        response.addHeader("Access-Control-Expose-Headers", "Authorization");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        List<String> available = user.getAvailableProfiles().stream().map(Enum::name).sorted().toList();
        String effectiveActive = activeProfile != null
                ? activeProfile.name()
                : (user.getAvailableProfiles().contains(ProfileEnum.ADMIN) ? ProfileEnum.ADMIN.name() : ProfileEnum.USER.name());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("token", token);
        body.put("type", "Bearer");
        body.put("idUsuario", user.getId());
        body.put("username", user.getUsername());
        body.put("activeProfile", effectiveActive);
        body.put("availableProfiles", available);

        response.getWriter().write(mapper.writeValueAsString(body));
    }

    @Override
    protected void unsuccessfulAuthentication(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException failed) throws IOException, ServletException {

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        ErrorResponse error = new ErrorResponse(401, "Credenciais inválidas");
        response.getWriter().write(error.toJson());
    }
}
