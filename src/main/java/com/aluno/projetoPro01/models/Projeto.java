package com.aluno.projetoPro01.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "projeto")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Projeto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_dev", nullable = false)
    private Dev dev;

    @Column(name = "nome_jogo", length = 120, nullable = false)
    private String nomeJogo;

    @Column(name = "sinopse", columnDefinition = "TEXT", nullable = false)
    private String sinopse;

    @Column(name = "generos", length = 150, nullable = false)
    private String generos;

    @Column(name = "tags", length = 255)
    private String tags;

    @Column(name = "link_projeto", length = 255)
    private String linkProjeto;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();
}
