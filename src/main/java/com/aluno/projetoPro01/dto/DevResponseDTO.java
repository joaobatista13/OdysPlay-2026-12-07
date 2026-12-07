package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Dev;

import java.time.LocalDate;

public record DevResponseDTO(
        Long id,
        Long idUsuario,
        String nome,
        String username,
        String especialidade,
        LocalDate dataNascimento,
        String status,
        String githubUrl,
        String biografia
) {
    public static DevResponseDTO from(Dev d) {
        if (d == null) return null;
        return new DevResponseDTO(
                d.getId(),
                d.getIdUsuario(),
                d.getUser() != null ? d.getUser().getNome() : null,
                d.getUser() != null ? d.getUser().getUsername() : null,
                d.getEspecialidade(),
                d.getDataNascimento(),
                d.getStatus(),
                d.getGithubUrl(),
                d.getBiografia()
        );
    }
}
