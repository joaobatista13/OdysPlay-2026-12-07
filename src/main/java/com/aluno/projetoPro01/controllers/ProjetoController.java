package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.ProjetoResponseDTO;
import com.aluno.projetoPro01.dto.ProjetoResponseDTO.ProjetoCreateDTO;
import com.aluno.projetoPro01.services.ProjetoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/projeto", "/projetos"})
public class ProjetoController {

    private final ProjetoService projetoService;

    public ProjetoController(ProjetoService projetoService) {
        this.projetoService = projetoService;
    }

    @GetMapping
    public ResponseEntity<List<ProjetoResponseDTO>> listarTodos() {
        return ResponseEntity.ok(projetoService.listarTodos());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DEV', 'ADMIN')")
    public ResponseEntity<ProjetoResponseDTO> criar(@Valid @RequestBody ProjetoCreateDTO dto) {
        ProjetoResponseDTO created = projetoService.criar(dto);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/projeto/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(uri).body(created);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DEV') and @ownedResourceAuthorization.ownsProjeto(#id))")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        projetoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
