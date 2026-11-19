package com.aluno.projetoPro01.controllers;
import com.aluno.projetoPro01.dto.*;
import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.services.NoticiaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;
@RestController
@RequestMapping({"/noticia", "/noticias"})
public class NoticiaController {
 private final NoticiaService service;
 public NoticiaController(NoticiaService service) { this.service=service; }
 @GetMapping("/{id}") public ResponseEntity<NoticiaResponseDTO> findById(@PathVariable Long id) { return ResponseEntity.ok(NoticiaResponseDTO.from(service.findById(id))); }
 @GetMapping public ResponseEntity<List<NoticiaResponseDTO>> findAll() { return ResponseEntity.ok(service.findAllSummary().stream().map(NoticiaResponseDTO::from).collect(Collectors.toList())); }
 @PostMapping public ResponseEntity<NoticiaResponseDTO> create(@Valid @RequestBody NoticiaCreateDTO dto) {
  Noticia n=new Noticia(); n.setTitulo(dto.titulo()); n.setAutor(dto.autor()); n.setConteudo(dto.conteudo()); n.setCategoria(dto.categoria()); n.setIdUsuario(dto.idUsuario()); n.setDataPublicacao(dto.dataPublicacao());
  Noticia created=service.create(n); URI uri=ServletUriComponentsBuilder.fromCurrentContextPath().path("/noticia/{id}").buildAndExpand(created.getId()).toUri();
  return ResponseEntity.created(uri).body(NoticiaResponseDTO.from(created));
 }
 @PutMapping("/{id}") public ResponseEntity<NoticiaResponseDTO> update(@PathVariable Long id,@RequestBody NoticiaUpdateDTO dto) {
  Noticia n=new Noticia(); n.setId(id); n.setTitulo(dto.titulo()); n.setAutor(dto.autor()); n.setConteudo(dto.conteudo()); n.setCategoria(dto.categoria());
  return ResponseEntity.ok(NoticiaResponseDTO.from(service.update(n)));
 }
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
}
