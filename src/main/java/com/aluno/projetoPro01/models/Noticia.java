package com.aluno.projetoPro01.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "noticia")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Noticia {

    public interface CreateNoticia {}
    public interface UpdateNoticia {}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @Column(name = "id")
    private Long id;

    @ManyToOne
    @JoinColumn(name = "idUsuario", nullable = false)
    @JsonIgnoreProperties({"dev", "empresa", "noticias", "comunidades", "password"})
    private User user;

    @Column(name = "titulo", length = 100, nullable = false)
    @NotNull(groups = CreateNoticia.class)
    private String titulo;

    @Column(name = "autor", length = 100, nullable = false)
    @NotNull(groups = CreateNoticia.class)
    private String autor;

    @Column(name = "conteudo", columnDefinition = "TEXT", nullable = false)
    @NotNull(groups = CreateNoticia.class)
    private String conteudo;

    @Column(name = "dataPublicacao", nullable = false)
    private LocalDateTime dataPublicacao;

    @Column(name = "categoria", length = 50, nullable = false)
    @NotNull(groups = CreateNoticia.class)
    private String categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_comunidade", nullable = true)
    @JsonIgnoreProperties({"user"})
    private Comunidade comunidade;

    @JsonProperty("idUsuario")
    public Long getIdUsuario() {
        return user != null ? user.getId() : null;
    }

    @JsonProperty("idUsuario")
    public void setIdUsuario(Long idUsuario) {
        if (idUsuario != null) {
            this.user = new User();
            this.user.setId(idUsuario);
        }
    }

    @JsonProperty("idComunidade")
    public Long getIdComunidade() {
        return comunidade != null ? comunidade.getId() : null;
    }

    @JsonProperty("idComunidade")
    public void setIdComunidade(Long idComunidade) {
        if (idComunidade != null) {
            this.comunidade = new Comunidade();
            this.comunidade.setId(idComunidade);
        } else {
            this.comunidade = null;
        }
    }
}
