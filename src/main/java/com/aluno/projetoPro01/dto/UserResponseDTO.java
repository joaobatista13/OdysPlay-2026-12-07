package com.aluno.projetoPro01.dto;

import com.aluno.projetoPro01.models.User;

import java.util.List;

public record UserResponseDTO(
        Long id,
        String nome,
        String username,
        String email,
        String biografia,
        List<String> profiles) {

    public static UserResponseDTO from(User u) {
        List<String> profileNames = u.getProfiles() == null
                ? List.of()
                : u.getProfiles().stream().map(Enum::name).sorted().toList();
        return new UserResponseDTO(u.getId(), u.getNome(), u.getUsername(), u.getEmail(), u.getBiografia(), profileNames);
    }
}
