package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.PerfilPublicoDTO;
import com.aluno.projetoPro01.services.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/perfil")
public class PerfilController {

    private final UserService userService;

    public PerfilController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<PerfilPublicoDTO> getPublicProfile(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.buildPublicProfile(userId));
    }
}
