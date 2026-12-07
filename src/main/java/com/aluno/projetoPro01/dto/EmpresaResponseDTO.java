package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.Empresa;

public record EmpresaResponseDTO(
        Long id,
        Long idUsuario,
        String username,
        String nomeEmpresa,
        String descricao,
        String cnpj,
        String websiteUrl,
        String setor
) {
    public static EmpresaResponseDTO from(Empresa e) {
        if (e == null) return null;
        return new EmpresaResponseDTO(
                e.getId(),
                e.getIdUsuario(),
                e.getUser() != null ? e.getUser().getUsername() : null,
                e.getNomeEmpresa(),
                e.getDescricao(),
                e.getCnpj(),
                e.getWebsiteUrl(),
                e.getSetor()
        );
    }
}
