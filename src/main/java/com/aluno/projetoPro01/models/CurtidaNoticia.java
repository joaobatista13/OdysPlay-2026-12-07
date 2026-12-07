package com.aluno.projetoPro01.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "curtida_noticia",
    uniqueConstraints = @UniqueConstraint(name = "uk_curtida_user_noticia", columnNames = {"id_usuario", "id_noticia"})
)
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class CurtidaNoticia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_noticia", nullable = false)
    private Noticia noticia;

    @Column(name = "data_curtida", nullable = false)
    private LocalDateTime dataCurtida = LocalDateTime.now();
}
