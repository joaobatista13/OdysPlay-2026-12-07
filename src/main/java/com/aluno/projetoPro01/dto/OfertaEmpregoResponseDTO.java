package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Candidatura;
import com.aluno.projetoPro01.models.OfertaEmprego;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public record OfertaEmpregoResponseDTO(
        Long id,
        Long idEmpresa,
        String nomeEmpresa,
        String setorEmpresa,
        String titulo,
        String descricao,
        String requisitos,
        String tipoContrato,
        String modalidade,
        String nivel,
        String salario,
        Boolean ativa,
        LocalDateTime dataPublicacao,
        long candidaturasCount,
        boolean jaCandidatado,
        String statusCandidatura) {

    public record OfertaEmpregoCreateDTO(
            @NotBlank(message = "Título da vaga é obrigatório.") String titulo,
            @NotBlank(message = "Descrição é obrigatória.") String descricao,
            String requisitos,
            @NotBlank(message = "Tipo de contrato é obrigatório.") String tipoContrato,
            @NotBlank(message = "Modalidade é obrigatória.") String modalidade,
            @NotBlank(message = "Nível é obrigatório.") String nivel,
            String salario) {}

    public record CandidaturaRequestDTO(String mensagem) {}

    public record CandidaturaStatusUpdateDTO(@NotBlank String status) {}

    public record CandidaturaResponseDTO(
            Long id,
            Long idOferta,
            String tituloOferta,
            String nomeEmpresa,
            Long idDev,
            String devNome,
            String devUsername,
            String devEspecialidade,
            String devGithubUrl,
            String mensagem,
            String status,
            LocalDateTime dataCandidatura) {

        public static CandidaturaResponseDTO from(Candidatura c) {
            return new CandidaturaResponseDTO(
                    c.getId(),
                    c.getOferta() != null ? c.getOferta().getId() : null,
                    c.getOferta() != null ? c.getOferta().getTitulo() : null,
                    c.getOferta() != null && c.getOferta().getEmpresa() != null ? c.getOferta().getEmpresa().getNomeEmpresa() : null,
                    c.getDev() != null ? c.getDev().getId() : null,
                    c.getDev() != null && c.getDev().getUser() != null ? c.getDev().getUser().getNome() : null,
                    c.getDev() != null && c.getDev().getUser() != null ? c.getDev().getUser().getUsername() : null,
                    c.getDev() != null ? c.getDev().getEspecialidade() : null,
                    c.getDev() != null ? c.getDev().getGithubUrl() : null,
                    c.getMensagem(),
                    c.getStatus() != null ? c.getStatus().name() : null,
                    c.getDataCandidatura()
            );
        }
    }

    public static OfertaEmpregoResponseDTO from(OfertaEmprego o, long candidaturasCount, boolean jaCandidatado, String statusCandidatura) {
        return new OfertaEmpregoResponseDTO(
                o.getId(),
                o.getEmpresa() != null ? o.getEmpresa().getId() : null,
                o.getEmpresa() != null ? o.getEmpresa().getNomeEmpresa() : null,
                o.getEmpresa() != null ? o.getEmpresa().getSetor() : null,
                o.getTitulo(),
                o.getDescricao(),
                o.getRequisitos(),
                o.getTipoContrato(),
                o.getModalidade(),
                o.getNivel(),
                o.getSalario(),
                o.getAtiva(),
                o.getDataPublicacao(),
                candidaturasCount,
                jaCandidatado,
                statusCandidatura
        );
    }
}
