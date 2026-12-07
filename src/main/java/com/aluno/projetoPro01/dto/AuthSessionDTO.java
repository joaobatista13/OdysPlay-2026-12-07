package com.aluno.projetoPro01.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record AuthSessionDTO(
        String token,
        String type,
        String activeProfile,
        List<String> availableProfiles,
        UserResponseDTO user,
        DevResponseDTO dev,
        EmpresaResponseDTO empresa
) {
    public record SwitchProfileRequest(@NotBlank(message = "Informe o perfil desejado.") String profile) {}
}
