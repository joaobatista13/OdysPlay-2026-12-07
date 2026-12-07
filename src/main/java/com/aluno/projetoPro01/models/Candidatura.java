package com.aluno.projetoPro01.models;

import com.aluno.projetoPro01.models.enums.StatusCandidaturaEnum;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "candidatura",
    uniqueConstraints = @UniqueConstraint(name = "uk_candidatura_oferta_dev", columnNames = {"id_oferta", "id_dev"})
)
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Candidatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_oferta", nullable = false)
    private OfertaEmprego oferta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_dev", nullable = false)
    private Dev dev;

    @Column(name = "mensagem", columnDefinition = "TEXT")
    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false, columnDefinition = "VARCHAR(30)")
    private StatusCandidaturaEnum status = StatusCandidaturaEnum.ENVIADA;

    @Column(name = "data_candidatura", nullable = false)
    private LocalDateTime dataCandidatura = LocalDateTime.now();
}
