package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.projection.NoticiaSummary;

import java.time.LocalDateTime;

public record NoticiaResponseDTO(
        Long id,
        String titulo,
        String autor,
        String conteudo,
        LocalDateTime dataPublicacao,
        String categoria,
        Long idUsuario,
        String autorUsername,
        Long idComunidade,
        String nomeComunidade,
        long likesCount,
        long commentsCount,
        boolean curtidaPeloUsuario) {

    public static NoticiaResponseDTO from(NoticiaSummary n) {
        return new NoticiaResponseDTO(
                n.getId(), n.getTitulo(), n.getAutor(), null, n.getDataPublicacao(),
                n.getCategoria(), null, null, null, null, 0L, 0L, false);
    }

    public static NoticiaResponseDTO from(Noticia n) {
        return from(n, 0L, 0L, false);
    }

    public static NoticiaResponseDTO from(Noticia n, long likesCount, long commentsCount, boolean curtidaPeloUsuario) {
        return new NoticiaResponseDTO(
                n.getId(),
                n.getTitulo(),
                n.getAutor(),
                n.getConteudo(),
                n.getDataPublicacao(),
                n.getCategoria(),
                n.getIdUsuario(),
                n.getUser() != null ? n.getUser().getUsername() : null,
                n.getIdComunidade(),
                n.getComunidade() != null ? n.getComunidade().getNome() : null,
                likesCount,
                commentsCount,
                curtidaPeloUsuario);
    }
}
