package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.CandidaturaRequestDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.CandidaturaResponseDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.CandidaturaStatusUpdateDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.OfertaEmpregoCreateDTO;
import com.aluno.projetoPro01.services.OfertaEmpregoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/oferta", "/ofertas"})
public class OfertaEmpregoController {

    private final OfertaEmpregoService service;

    public OfertaEmpregoController(OfertaEmpregoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<OfertaEmpregoResponseDTO>> listar(
            @RequestParam(required = false) String nivel,
            @RequestParam(required = false) String modalidade,
            @RequestParam(required = false) String tipoContrato,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(service.listarFiltradas(nivel, modalidade, tipoContrato, q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OfertaEmpregoResponseDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorIdDto(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPRESA', 'ADMIN')")
    public ResponseEntity<OfertaEmpregoResponseDTO> criar(@Valid @RequestBody OfertaEmpregoCreateDTO dto) {
        OfertaEmpregoResponseDTO created = service.criar(dto);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/oferta/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(uri).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('EMPRESA') and @ownedResourceAuthorization.ownsOferta(#id))")
    public ResponseEntity<Void> atualizar(@PathVariable Long id, @Valid @RequestBody OfertaEmpregoCreateDTO dto) {
        service.atualizar(id, dto);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('EMPRESA') and @ownedResourceAuthorization.ownsOferta(#id))")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/candidatar")
    @PreAuthorize("hasRole('DEV')")
    public ResponseEntity<CandidaturaResponseDTO> candidatar(
            @PathVariable Long id,
            @RequestBody(required = false) CandidaturaRequestDTO request) {
        CandidaturaResponseDTO created = service.candidatar(id, request);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/oferta/{id}/candidaturas").buildAndExpand(id).toUri();
        return ResponseEntity.created(uri).body(created);
    }

    @GetMapping("/{id}/candidaturas")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('EMPRESA') and @ownedResourceAuthorization.ownsOferta(#id))")
    public ResponseEntity<List<CandidaturaResponseDTO>> listarCandidaturas(@PathVariable Long id) {
        return ResponseEntity.ok(service.listarCandidaturasDaOferta(id));
    }

    @PatchMapping("/candidatura/{candidaturaId}/status")
    @PreAuthorize("hasAnyRole('EMPRESA', 'ADMIN')")
    public ResponseEntity<CandidaturaResponseDTO> atualizarStatus(
            @PathVariable Long candidaturaId,
            @Valid @RequestBody CandidaturaStatusUpdateDTO dto) {
        return ResponseEntity.ok(service.atualizarStatusCandidatura(candidaturaId, dto.status()));
    }
}
