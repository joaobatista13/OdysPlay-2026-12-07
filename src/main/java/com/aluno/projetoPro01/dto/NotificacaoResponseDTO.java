package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Notificacao;

import java.time.LocalDateTime;

public record NotificacaoResponseDTO(
        Long id,
        String titulo,
        String mensagem,
        String tipo,
        String corHex,
        String categoriaEvento,
        boolean lida,
        String linkReferencia,
        LocalDateTime dataCriacao) {

    public static NotificacaoResponseDTO from(Notificacao n) {
        String cor = switch (n.getTipo()) {
            case SUCESSO -> "#00D9C0";
            case ERRO -> "#AF0000";
            case AVISO -> "#F59E0B";
            case INFORMATIVO -> "#D4AF37";
        };
        return new NotificacaoResponseDTO(
                n.getId(),
                n.getTitulo(),
                n.getMensagem(),
                n.getTipo().name(),
                cor,
                n.getCategoriaEvento(),
                n.isLida(),
                n.getLinkReferencia(),
                n.getDataCriacao()
        );
    }
}
