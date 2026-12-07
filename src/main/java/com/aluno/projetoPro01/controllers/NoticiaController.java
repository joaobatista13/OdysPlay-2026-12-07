package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.ComentarioResponseDTO;
import com.aluno.projetoPro01.dto.ComentarioResponseDTO.ComentarioCreateDTO;
import com.aluno.projetoPro01.dto.NoticiaCreateDTO;
import com.aluno.projetoPro01.dto.NoticiaResponseDTO;
import com.aluno.projetoPro01.dto.NoticiaUpdateDTO;
import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.services.NoticiaService;
import com.aluno.projetoPro01.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping({"/noticia", "/noticias"})
public class NoticiaController {

    private final NoticiaService service;
    private final UserService userService;

    public NoticiaController(NoticiaService service, UserService userService) {
        this.service = service;
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<NoticiaResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findByIdDto(id));
    }

    @GetMapping
    public ResponseEntity<List<NoticiaResponseDTO>> findAll(
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Long comunidadeId,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(service.findFiltered(categoria, comunidadeId, q));
    }

    @GetMapping("/recomendados")
    public ResponseEntity<List<NoticiaResponseDTO>> recomendados() {
        return ResponseEntity.ok(service.findRecomendados());
    }

    @GetMapping("/favoritos")
    public ResponseEntity<List<NoticiaResponseDTO>> favoritos() {
        return ResponseEntity.ok(service.findFavoritos());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or #dto.idUsuario() == null or @ownedResourceAuthorization.canCreateForUser(#dto.idUsuario())")
    public ResponseEntity<NoticiaResponseDTO> create(@Valid @RequestBody NoticiaCreateDTO dto) {
        Noticia n = new Noticia();
        n.setTitulo(dto.titulo());
        n.setAutor(dto.autor());
        n.setConteudo(dto.conteudo());
        n.setCategoria(dto.categoria());
        n.setIdUsuario(dto.idUsuario());
        n.setDataPublicacao(dto.dataPublicacao());
        n.setIdComunidade(dto.idComunidade());
        Noticia created = service.create(n);
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/noticia/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(uri).body(service.toDto(created, userService.authenticated().getId()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsNoticia(#id)")
    public ResponseEntity<Void> update(@PathVariable Long id, @RequestBody NoticiaUpdateDTO dto) {
        Noticia n = new Noticia();
        n.setId(id);
        n.setTitulo(dto.titulo());
        n.setAutor(dto.autor());
        n.setConteudo(dto.conteudo());
        n.setCategoria(dto.categoria());
        service.update(n);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @ownedResourceAuthorization.ownsNoticia(#id)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/curtir")
    public ResponseEntity<NoticiaResponseDTO> toggleCurtida(@PathVariable Long id) {
        return ResponseEntity.ok(service.toggleCurtida(id));
    }

    @GetMapping("/{id}/comentarios")
    public ResponseEntity<List<ComentarioResponseDTO>> listarComentarios(@PathVariable Long id) {
        return ResponseEntity.ok(service.listarComentarios(id));
    }

    @PostMapping("/{id}/comentarios")
    public ResponseEntity<ComentarioResponseDTO> adicionarComentario(
            @PathVariable Long id,
            @Valid @RequestBody ComentarioCreateDTO dto) {
        ComentarioResponseDTO created = service.adicionarComentario(id, dto.conteudo());
        URI uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/noticia/{id}/comentarios").buildAndExpand(id).toUri();
        return ResponseEntity.created(uri).body(created);
    }

    @DeleteMapping("/{noticiaId}/comentarios/{comentarioId}")
    public ResponseEntity<Void> removerComentario(
            @PathVariable Long noticiaId,
            @PathVariable Long comentarioId) {
        service.removerComentario(noticiaId, comentarioId);
        return ResponseEntity.noContent().build();
    }
}
