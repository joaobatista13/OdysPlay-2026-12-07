package com.aluno.projetoPro01.models;

import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notificacao")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private User user;

    @Column(name = "titulo", length = 120, nullable = false)
    private String titulo;

    @Column(name = "mensagem", columnDefinition = "TEXT", nullable = false)
    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 20, nullable = false, columnDefinition = "VARCHAR(20)")
    private TipoNotificacaoEnum tipo = TipoNotificacaoEnum.INFORMATIVO;

    @Column(name = "categoria_evento", length = 40, nullable = false)
    private String categoriaEvento = "SISTEMA";

    @Column(name = "lida", nullable = false)
    private boolean lida = false;

    @Column(name = "link_referencia", length = 255)
    private String linkReferencia;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();
}
