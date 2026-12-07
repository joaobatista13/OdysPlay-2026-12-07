package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.GameResponseDTO;
import com.aluno.projetoPro01.dto.GameResponseDTO.GameJamInscricaoRequestDTO;
import com.aluno.projetoPro01.dto.GameResponseDTO.GameJamInscricaoResponseDTO;
import com.aluno.projetoPro01.dto.OrganizadoresDTO;
import com.aluno.projetoPro01.models.Game;
import com.aluno.projetoPro01.services.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/game", "/games"})
public class GameController {

    @Autowired
    private GameService gameService;

    @GetMapping("/{id}")
    public ResponseEntity<GameResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok().body(this.gameService.findByIdDto(id));
    }

    @GetMapping
    public ResponseEntity<List<GameResponseDTO>> findAll() {
        return ResponseEntity.ok().body(this.gameService.findAllDtos());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPRESA')")
    public ResponseEntity<GameResponseDTO> create(@Validated(Game.CreateGame.class) @RequestBody Game obj) {
        Game created = this.gameService.create(obj);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/game/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(uri).body(this.gameService.toDto(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('EMPRESA') and @ownedResourceAuthorization.ownsGame(#id))")
    public ResponseEntity<Void> update(@RequestBody Game obj, @PathVariable Long id) {
        obj.setId(id);
        this.gameService.update(obj);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('EMPRESA') and @ownedResourceAuthorization.ownsGame(#id))")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        this.gameService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/organizadores")
    public ResponseEntity<OrganizadoresDTO> findOrganizadores(@PathVariable Long id) {
        OrganizadoresDTO dto = this.gameService.findOrganizadores(id);
        return ResponseEntity.ok().body(dto);
    }

    @PostMapping("/{id}/inscrever")
    @PreAuthorize("hasRole('DEV')")
    public ResponseEntity<GameJamInscricaoResponseDTO> inscrever(
            @PathVariable Long id,
            @RequestBody(required = false) GameJamInscricaoRequestDTO request) {
        GameJamInscricaoResponseDTO created = this.gameService.inscreverDev(id, request);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/game/{id}/inscricoes").buildAndExpand(id).toUri();
        return ResponseEntity.created(uri).body(created);
    }

    @DeleteMapping("/{id}/inscrever")
    @PreAuthorize("hasRole('DEV')")
    public ResponseEntity<Void> cancelarInscricao(@PathVariable Long id) {
        this.gameService.cancelarInscricao(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/inscricoes")
    public ResponseEntity<List<GameJamInscricaoResponseDTO>> listarInscricoes(@PathVariable Long id) {
        return ResponseEntity.ok(this.gameService.listarInscricoes(id));
    }
}
