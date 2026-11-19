package com.aluno.projetoPro01.dto;
import com.aluno.projetoPro01.models.Noticia;
import java.time.LocalDateTime;
public record NoticiaResponseDTO(Long id, String titulo, String autor, String conteudo, LocalDateTime dataPublicacao, String categoria, Long idUsuario) {
 public static NoticiaResponseDTO from(com.aluno.projetoPro01.projection.NoticiaSummary n) { return new NoticiaResponseDTO(n.getId(),n.getTitulo(),n.getAutor(),null,n.getDataPublicacao(),n.getCategoria(),null); }
 public static NoticiaResponseDTO from(Noticia n) { return new NoticiaResponseDTO(n.getId(),n.getTitulo(),n.getAutor(),n.getConteudo(),n.getDataPublicacao(),n.getCategoria(),n.getIdUsuario()); }
}
