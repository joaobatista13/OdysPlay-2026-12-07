package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Comentario;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public record ComentarioResponseDTO(
        Long id,
        Long idNoticia,
        Long idUsuario,
        String autorNome,
        String autorUsername,
        String conteudo,
        LocalDateTime dataCriacao) {

    public record ComentarioCreateDTO(@NotBlank(message = "Conteúdo do comentário é obrigatório.") String conteudo) {}

    public static ComentarioResponseDTO from(Comentario c) {
        return new ComentarioResponseDTO(
                c.getId(),
                c.getNoticia() != null ? c.getNoticia().getId() : null,
                c.getUser() != null ? c.getUser().getId() : null,
                c.getUser() != null ? c.getUser().getNome() : null,
                c.getUser() != null ? c.getUser().getUsername() : null,
                c.getConteudo(),
                c.getDataCriacao()
        );
    }
}
