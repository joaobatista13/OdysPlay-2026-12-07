package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.AuthSessionDTO;
import com.aluno.projetoPro01.dto.AuthSessionDTO.SwitchProfileRequest;
import com.aluno.projetoPro01.dto.RegisterRequestDTO;
import com.aluno.projetoPro01.services.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthSessionDTO> register(@Valid @RequestBody RegisterRequestDTO request) {
        AuthSessionDTO session = authService.register(request);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/user/{id}")
                .buildAndExpand(session.user().id())
                .toUri();
        return ResponseEntity.created(uri).body(session);
    }

    @GetMapping("/me")
    public ResponseEntity<AuthSessionDTO> me() {
        return ResponseEntity.ok(authService.getCurrentSession());
    }

    @PostMapping("/switch-profile")
    public ResponseEntity<AuthSessionDTO> switchProfile(@Valid @RequestBody SwitchProfileRequest request) {
        return ResponseEntity.ok(authService.switchProfile(request.profile()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        return ResponseEntity.ok(Map.of("message", "Sessão encerrada no cliente com sucesso."));
    }
}
