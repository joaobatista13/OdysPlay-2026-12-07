package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.ComunidadeResponseDTO;
import com.aluno.projetoPro01.dto.NoticiaResponseDTO;
import com.aluno.projetoPro01.dto.UserResponseDTO;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.services.ComunidadeService;
import com.aluno.projetoPro01.services.NoticiaService;
import com.aluno.projetoPro01.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/user", "/users"})
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private NoticiaService noticiaService;

    @Autowired
    private ComunidadeService comunidadeService;

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or principal.id == #id")
    public ResponseEntity<UserResponseDTO> findById(@PathVariable Long id) {
        User obj = this.userService.findById(id);
        return ResponseEntity.ok().body(UserResponseDTO.from(obj));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponseDTO>> findAll() {
        List<UserResponseDTO> list = this.userService.findAll().stream().map(UserResponseDTO::from).toList();
        return ResponseEntity.ok().body(list);
    }

    @PostMapping
    public ResponseEntity<UserResponseDTO> create(@Validated(User.CreateUser.class) @RequestBody User obj) {
        User created = this.userService.create(obj);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/user/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(uri).body(UserResponseDTO.from(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or principal.id == #id")
    public ResponseEntity<Void> update(@RequestBody User obj, @PathVariable Long id) {
        obj.setId(id);
        this.userService.update(obj);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or principal.id == #id")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        this.userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/noticias")
    @PreAuthorize("hasRole('ADMIN') or principal.id == #id")
    public ResponseEntity<List<NoticiaResponseDTO>> findNoticiasByUserId(@PathVariable Long id) {
        List<NoticiaResponseDTO> list = this.userService.findNoticiasByUserId(id).stream()
                .map(n -> noticiaService.toDto(n, userService.authenticated().getId()))
                .toList();
        return ResponseEntity.ok().body(list);
    }

    @GetMapping("/{id}/comunidades")
    @PreAuthorize("hasRole('ADMIN') or principal.id == #id")
    public ResponseEntity<List<ComunidadeResponseDTO>> findComunidadesByUserId(@PathVariable Long id) {
        List<ComunidadeResponseDTO> list = this.userService.findComunidadesByUserId(id).stream()
                .map(c -> comunidadeService.toDto(c, userService.authenticated().getId()))
                .toList();
        return ResponseEntity.ok().body(list);
    }

    @GetMapping("/test-error-500")
    public ResponseEntity<Void> triggerError500() {
        throw new RuntimeException("Simulação de erro inesperado no servidor.");
    }

    @GetMapping("/test-protegido")
    public ResponseEntity<String> testProtegido() {
        return ResponseEntity.ok("Acesso permitido: você está autenticado.");
    }
}
