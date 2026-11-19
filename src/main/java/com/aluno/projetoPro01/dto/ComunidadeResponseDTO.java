package com.aluno.projetoPro01.dto;
import com.aluno.projetoPro01.models.Comunidade;
import java.time.LocalDateTime;
public record ComunidadeResponseDTO(Long id, String nome, String regras, String descricao, LocalDateTime dataCriacao, String topicoPrincipal, Long idUsuario) {
 public static ComunidadeResponseDTO from(com.aluno.projetoPro01.projection.ComunidadeSummary c) { return new ComunidadeResponseDTO(c.getId(),c.getNome(),null,c.getDescricao(),c.getDataCriacao(),c.getTopicoPrincipal(),null); }
 public static ComunidadeResponseDTO from(Comunidade c) { return new ComunidadeResponseDTO(c.getId(),c.getNome(),c.getRegras(),c.getDescricao(),c.getDataCriacao(),c.getTopicoPrincipal(),c.getIdUsuario()); }
}
