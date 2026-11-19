package com.aluno.projetoPro01.dto;
import com.aluno.projetoPro01.models.User;
public record UserResponseDTO(Long id, String nome, String username, String email, String biografia) {
 public static UserResponseDTO from(User u) { return new UserResponseDTO(u.getId(),u.getNome(),u.getUsername(),u.getEmail(),u.getBiografia()); }
}
