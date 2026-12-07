package com.aluno.projetoPro01.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RegisterRequestDTO(
        String tipoPerfil,
        @NotBlank(message = "Nome é obrigatório.") @Size(max = 100) String nome,
        @NotBlank(message = "Username é obrigatório.") @Size(min = 3, max = 50) String username,
        @NotBlank(message = "E-mail é obrigatório.") @Email(message = "E-mail inválido.") @Size(max = 100) String email,
        @NotBlank(message = "Senha é obrigatória.") @Size(min = 6, max = 100, message = "A senha deve ter ao menos 6 caracteres.") String password,
        @Size(max = 255) String biografia,
        // Campos específicos de Dev
        String especialidade,
        LocalDate dataNascimento,
        String status,
        String githubUrl,
        String biografiaDev,
        // Campos específicos de Empresa
        String nomeEmpresa,
        String cnpj,
        String setor,
        String websiteUrl,
        String descricaoEmpresa
) {}
