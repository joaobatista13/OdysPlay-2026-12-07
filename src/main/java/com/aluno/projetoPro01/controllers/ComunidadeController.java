package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.ComunidadeCreateDTO;
import com.aluno.projetoPro01.dto.ComunidadeResponseDTO;
import com.aluno.projetoPro01.dto.ComunidadeUpdateDTO;
import com.aluno.projetoPro01.dto.UserResponseDTO;
import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.services.ComunidadeService;
import com.aluno.projetoPro01.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/comunidade", "/comunidades"})
public class ComunidadeController {

    private final ComunidadeService service;
    private final UserService userService;

    public ComunidadeController(ComunidadeService service, UserService userService) {
        this.service = service;
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ComunidadeResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findByIdDto(id));
    }

    @GetMapping
    public ResponseEntity<List<ComunidadeResponseDTO>> findAll(
            @RequestParam(required = false) String topico,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(service.findFiltered(topico, q));
    }

    @GetMapping("/minhas")
    public ResponseEntity<List<ComunidadeResponseDTO>> minhasComunidades() {
        return ResponseEntity.ok(service.listarParticipacoesDoUsuario(userService.authenticated().getId()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or #dto.idUsuario() == null or @ownedResourceAuthorization.canCreateForUser(#dto.idUsuario())")
    public ResponseEntity<ComunidadeResponseDTO> create(@Valid @RequestBody ComunidadeCreateDTO dto) {
        Comunidade c = new Comunidade();
        c.setNome(dto.nome());
        c.setRegras(dto.regras());
        c.setDescricao(dto.descricao());
        c.setTopicoPrincipal(dto.topicoPrincipal());
        c.setIdUsuario(dto.idUsuario());
        Comunidade created = service.create(c);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/comunidade/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(uri).body(service.toDto(created, userService.authenticated().getId()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsComunidade(#id)")
    public ResponseEntity<Void> update(@PathVariable Long id, @RequestBody ComunidadeUpdateDTO dto) {
        Comunidade c = new Comunidade();
        c.setId(id);
        c.setNome(dto.nome());
        c.setRegras(dto.regras());
        c.setDescricao(dto.descricao());
        c.setTopicoPrincipal(dto.topicoPrincipal());
        service.update(c);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsComunidade(#id)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/entrar")
    public ResponseEntity<ComunidadeResponseDTO> entrar(@PathVariable Long id) {
        return ResponseEntity.ok(service.entrar(id));
    }

    @DeleteMapping("/{id}/sair")
    public ResponseEntity<ComunidadeResponseDTO> sair(@PathVariable Long id) {
        return ResponseEntity.ok(service.sair(id));
    }

    @GetMapping("/{id}/membros")
    public ResponseEntity<List<UserResponseDTO>> membros(@PathVariable Long id) {
        return ResponseEntity.ok(service.listarMembros(id));
    }
}
