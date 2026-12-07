package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Game;
import com.aluno.projetoPro01.models.GameJamInscricao;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record GameResponseDTO(
        Long id,
        Long idDev,
        Long idEmpresa,
        String nomeEmpresa,
        String nomeGameJam,
        String tema,
        String regras,
        String descricaoGameJam,
        String premios,
        LocalDate dataLimiteInscricao,
        LocalDate dataResultado,
        Integer maxParticipantes,
        String tipo,
        long inscritosCount,
        boolean inscritoPeloDev) {

    public record GameJamInscricaoRequestDTO(String nomeProjeto, String observacao) {}

    public record GameJamInscricaoResponseDTO(
            Long id,
            Long idGame,
            String nomeGameJam,
            Long idDev,
            String devNome,
            String devUsername,
            String devEspecialidade,
            String nomeProjeto,
            String observacao,
            String status,
            LocalDateTime dataInscricao) {

        public static GameJamInscricaoResponseDTO from(GameJamInscricao i) {
            return new GameJamInscricaoResponseDTO(
                    i.getId(),
                    i.getGame() != null ? i.getGame().getId() : null,
                    i.getGame() != null ? i.getGame().getNomeGameJam() : null,
                    i.getDev() != null ? i.getDev().getId() : null,
                    i.getDev() != null && i.getDev().getUser() != null ? i.getDev().getUser().getNome() : null,
                    i.getDev() != null && i.getDev().getUser() != null ? i.getDev().getUser().getUsername() : null,
                    i.getDev() != null ? i.getDev().getEspecialidade() : null,
                    i.getNomeProjeto(),
                    i.getObservacao(),
                    i.getStatus(),
                    i.getDataInscricao()
            );
        }
    }

    public static GameResponseDTO from(Game g, long inscritosCount, boolean inscritoPeloDev) {
        return new GameResponseDTO(
                g.getId(),
                g.getIdDev(),
                g.getIdEmpresa(),
                g.getEmpresa() != null ? g.getEmpresa().getNomeEmpresa() : null,
                g.getNomeGameJam(),
                g.getTema(),
                g.getRegras(),
                g.getDescricaoGameJam(),
                g.getPremios(),
                g.getDataLimiteInscricao(),
                g.getDataResultado(),
                g.getMaxParticipantes(),
                g.getTipo(),
                inscritosCount,
                inscritoPeloDev
        );
    }
}
