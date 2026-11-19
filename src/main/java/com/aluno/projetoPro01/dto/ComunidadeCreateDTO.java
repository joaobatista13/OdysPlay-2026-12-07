package com.aluno.projetoPro01.dto;
import jakarta.validation.constraints.NotBlank;
public record ComunidadeCreateDTO(@NotBlank String nome, String regras, @NotBlank String descricao, @NotBlank String topicoPrincipal, Long idUsuario) {}
