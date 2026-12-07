package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.EmpresaResponseDTO;
import com.aluno.projetoPro01.dto.GameResponseDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO;
import com.aluno.projetoPro01.models.Empresa;
import com.aluno.projetoPro01.services.EmpresaService;
import com.aluno.projetoPro01.services.GameService;
import com.aluno.projetoPro01.services.OfertaEmpregoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/empresa", "/empresas"})
public class EmpresaController {

    @Autowired
    private EmpresaService empresaService;

    @Autowired
    private GameService gameService;

    @Autowired
    private OfertaEmpregoService ofertaEmpregoService;

    @GetMapping("/{id}")
    public ResponseEntity<EmpresaResponseDTO> findById(@PathVariable Long id) {
        Empresa obj = this.empresaService.findById(id);
        return ResponseEntity.ok().body(EmpresaResponseDTO.from(obj));
    }

    @GetMapping
    public ResponseEntity<List<EmpresaResponseDTO>> findAll() {
        List<EmpresaResponseDTO> list = this.empresaService.findAll().stream()
                .map(EmpresaResponseDTO::from)
                .toList();
        return ResponseEntity.ok().body(list);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or #obj.idUsuario == null or @ownedResourceAuthorization.canCreateForUser(#obj.idUsuario)")
    public ResponseEntity<EmpresaResponseDTO> create(@Validated(Empresa.CreateEmpresa.class) @RequestBody Empresa obj) {
        Empresa created = this.empresaService.create(obj);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/empresa/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(uri).body(EmpresaResponseDTO.from(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsEmpresa(#id)")
    public ResponseEntity<Void> update(@RequestBody Empresa obj, @PathVariable Long id) {
        obj.setId(id);
        this.empresaService.update(obj);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsEmpresa(#id)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        this.empresaService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/games")
    public ResponseEntity<List<GameResponseDTO>> findGamesByEmpresaId(@PathVariable Long id) {
        List<GameResponseDTO> list = this.empresaService.findGamesByEmpresaId(id).stream()
                .map(gameService::toDto)
                .toList();
        return ResponseEntity.ok().body(list);
    }

    @GetMapping("/{id}/ofertas")
    public ResponseEntity<List<OfertaEmpregoResponseDTO>> findOfertasByEmpresaId(@PathVariable Long id) {
        this.empresaService.findById(id);
        return ResponseEntity.ok(this.ofertaEmpregoService.listarPorEmpresa(id));
    }
}
