package com.aluno.projetoPro01.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "game_jam_inscricao",
    uniqueConstraints = @UniqueConstraint(name = "uk_game_jam_dev", columnNames = {"id_game", "id_dev"})
)
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class GameJamInscricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_game", nullable = false)
    private Game game;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_dev", nullable = false)
    private Dev dev;

    @Column(name = "nome_projeto", length = 120)
    private String nomeProjeto;

    @Column(name = "observacao", length = 255)
    private String observacao;

    @Column(name = "status", length = 30, nullable = false)
    private String status = "INSCRITO";

    @Column(name = "data_inscricao", nullable = false)
    private LocalDateTime dataInscricao = LocalDateTime.now();
}
