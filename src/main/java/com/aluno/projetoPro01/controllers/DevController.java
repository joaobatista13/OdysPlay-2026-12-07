package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.DevResponseDTO;
import com.aluno.projetoPro01.dto.GameResponseDTO;
import com.aluno.projetoPro01.dto.GameResponseDTO.GameJamInscricaoResponseDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.CandidaturaResponseDTO;
import com.aluno.projetoPro01.dto.ProjetoResponseDTO;
import com.aluno.projetoPro01.models.Dev;
import com.aluno.projetoPro01.services.DevService;
import com.aluno.projetoPro01.services.GameService;
import com.aluno.projetoPro01.services.OfertaEmpregoService;
import com.aluno.projetoPro01.services.ProjetoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/dev", "/devs"})
public class DevController {

    @Autowired
    private DevService devService;

    @Autowired
    private ProjetoService projetoService;

    @Autowired
    private GameService gameService;

    @Autowired
    private OfertaEmpregoService ofertaEmpregoService;

    @GetMapping("/{id}")
    public ResponseEntity<DevResponseDTO> findById(@PathVariable Long id) {
        Dev obj = this.devService.findById(id);
        return ResponseEntity.ok().body(DevResponseDTO.from(obj));
    }

    @GetMapping
    public ResponseEntity<List<DevResponseDTO>> findAll() {
        List<DevResponseDTO> list = this.devService.findAll().stream().map(DevResponseDTO::from).toList();
        return ResponseEntity.ok().body(list);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or #obj.idUsuario == null or @ownedResourceAuthorization.canCreateForUser(#obj.idUsuario)")
    public ResponseEntity<DevResponseDTO> create(@Validated(Dev.CreateDev.class) @RequestBody Dev obj) {
        Dev created = this.devService.create(obj);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/dev/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(uri).body(DevResponseDTO.from(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsDev(#id)")
    public ResponseEntity<Void> update(@RequestBody Dev obj, @PathVariable Long id) {
        obj.setId(id);
        this.devService.update(obj);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsDev(#id)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        this.devService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/games")
    public ResponseEntity<List<GameResponseDTO>> findGamesByDevId(@PathVariable Long id) {
        List<GameResponseDTO> list = this.devService.findGamesByDevId(id).stream()
                .map(gameService::toDto)
                .toList();
        return ResponseEntity.ok().body(list);
    }

    @GetMapping("/{id}/projetos")
    public ResponseEntity<List<ProjetoResponseDTO>> findProjetosByDevId(@PathVariable Long id) {
        this.devService.findById(id);
        return ResponseEntity.ok(this.projetoService.listarPorDev(id));
    }

    @GetMapping("/me/inscricoes")
    public ResponseEntity<List<GameJamInscricaoResponseDTO>> minhasInscricoes() {
        return ResponseEntity.ok(this.gameService.minhasInscricoes());
    }

    @GetMapping("/me/candidaturas")
    public ResponseEntity<List<CandidaturaResponseDTO>> minhasCandidaturas() {
        return ResponseEntity.ok(this.ofertaEmpregoService.minhasCandidaturas());
    }
}
