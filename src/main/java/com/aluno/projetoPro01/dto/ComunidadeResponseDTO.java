package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.projection.ComunidadeSummary;

import java.time.LocalDateTime;

public record ComunidadeResponseDTO(
        Long id,
        String nome,
        String regras,
        String descricao,
        LocalDateTime dataCriacao,
        String topicoPrincipal,
        Long idUsuario,
        String criadorNome,
        String criadorUsername,
        long membrosCount,
        boolean membro) {

    public static ComunidadeResponseDTO from(ComunidadeSummary c) {
        return new ComunidadeResponseDTO(
                c.getId(), c.getNome(), null, c.getDescricao(), c.getDataCriacao(),
                c.getTopicoPrincipal(), null, null, null, 0L, false);
    }

    public static ComunidadeResponseDTO from(Comunidade c) {
        return from(c, 0L, false);
    }

    public static ComunidadeResponseDTO from(Comunidade c, long membrosCount, boolean membro) {
        return new ComunidadeResponseDTO(
                c.getId(),
                c.getNome(),
                c.getRegras(),
                c.getDescricao(),
                c.getDataCriacao(),
                c.getTopicoPrincipal(),
                c.getIdUsuario(),
                c.getUser() != null ? c.getUser().getNome() : null,
                c.getUser() != null ? c.getUser().getUsername() : null,
                membrosCount,
                membro);
    }
}
