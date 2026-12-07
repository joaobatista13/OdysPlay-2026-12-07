package com.aluno.projetoPro01.dto;

import java.util.List;

public record PerfilPublicoDTO(
        Long id,
        String nome,
        String username,
        String biografia,
        List<String> availableProfiles,
        DevResponseDTO dev,
        EmpresaPublicaDTO empresa,
        List<NoticiaResponseDTO> publicacoes,
        List<ComunidadeResponseDTO> comunidades,
        List<ProjetoResponseDTO> projetos
) {
    public record EmpresaPublicaDTO(
            Long id,
            String nomeEmpresa,
            String descricao,
            String websiteUrl,
            String setor
    ) {}
}
