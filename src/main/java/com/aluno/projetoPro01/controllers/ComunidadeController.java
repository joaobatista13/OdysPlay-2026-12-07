package com.aluno.projetoPro01.controllers;
import com.aluno.projetoPro01.dto.*;
import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.services.ComunidadeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;
@RestController
@RequestMapping({"/comunidade", "/comunidades"})
public class ComunidadeController {
 private final ComunidadeService service;
 public ComunidadeController(ComunidadeService service) { this.service=service; }
 @GetMapping("/{id}") public ResponseEntity<ComunidadeResponseDTO> findById(@PathVariable Long id) { return ResponseEntity.ok(ComunidadeResponseDTO.from(service.findById(id))); }
 @GetMapping public ResponseEntity<List<ComunidadeResponseDTO>> findAll() { return ResponseEntity.ok(service.findAllSummary().stream().map(ComunidadeResponseDTO::from).collect(Collectors.toList())); }
 @PostMapping public ResponseEntity<ComunidadeResponseDTO> create(@Valid @RequestBody ComunidadeCreateDTO dto) {
  Comunidade c=new Comunidade(); c.setNome(dto.nome()); c.setRegras(dto.regras()); c.setDescricao(dto.descricao()); c.setTopicoPrincipal(dto.topicoPrincipal()); c.setIdUsuario(dto.idUsuario());
  Comunidade created=service.create(c); URI uri=ServletUriComponentsBuilder.fromCurrentContextPath().path("/comunidade/{id}").buildAndExpand(created.getId()).toUri();
  return ResponseEntity.created(uri).body(ComunidadeResponseDTO.from(created));
 }
 @PutMapping("/{id}") public ResponseEntity<ComunidadeResponseDTO> update(@PathVariable Long id,@RequestBody ComunidadeUpdateDTO dto) {
  Comunidade c=new Comunidade(); c.setId(id); c.setNome(dto.nome()); c.setRegras(dto.regras()); c.setDescricao(dto.descricao()); c.setTopicoPrincipal(dto.topicoPrincipal());
  return ResponseEntity.ok(ComunidadeResponseDTO.from(service.update(c)));
 }
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
}
