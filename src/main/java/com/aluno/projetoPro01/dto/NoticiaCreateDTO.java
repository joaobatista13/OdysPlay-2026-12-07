package com.aluno.projetoPro01.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;

public record NoticiaCreateDTO(
        @NotBlank String titulo,
        String autor,
        @NotBlank String conteudo,
        @NotBlank String categoria,
        Long idUsuario,
        LocalDateTime dataPublicacao,
        Long idComunidade) {
}
