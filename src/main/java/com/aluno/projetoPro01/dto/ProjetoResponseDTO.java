package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Projeto;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public record ProjetoResponseDTO(
        Long id,
        Long idDev,
        String devNome,
        String devUsername,
        String nomeJogo,
        String sinopse,
        String generos,
        String tags,
        String linkProjeto,
        LocalDateTime dataCriacao) {

    public record ProjetoCreateDTO(
            @NotBlank(message = "Nome do jogo é obrigatório.") String nomeJogo,
            @NotBlank(message = "Sinopse é obrigatória.") String sinopse,
            @NotBlank(message = "Gêneros são obrigatórios.") String generos,
            String tags,
            String linkProjeto) {}

    public static ProjetoResponseDTO from(Projeto p) {
        return new ProjetoResponseDTO(
                p.getId(),
                p.getDev() != null ? p.getDev().getId() : null,
                p.getDev() != null && p.getDev().getUser() != null ? p.getDev().getUser().getNome() : null,
                p.getDev() != null && p.getDev().getUser() != null ? p.getDev().getUser().getUsername() : null,
                p.getNomeJogo(),
                p.getSinopse(),
                p.getGeneros(),
                p.getTags(),
                p.getLinkProjeto(),
                p.getDataCriacao()
        );
    }
}
