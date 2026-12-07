package com.aluno.projetoPro01.models;

import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonProperty.Access;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "`user`")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class User {

    public interface CreateUser {}
    public interface UpdateUser {}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @Column(name = "id")
    private Long id;

    @Column(name = "nome", length = 100, nullable = false)
    @NotNull(groups = CreateUser.class)
    private String nome;

    @Column(name = "username", length = 50, nullable = false, unique = true)
    @NotNull(groups = CreateUser.class)
    private String username;

    @Column(name = "email", length = 100, nullable = false, unique = true)
    @NotNull(groups = CreateUser.class)
    private String email;

    @JsonProperty(access = Access.WRITE_ONLY)
    @Column(name = "password", length = 255, nullable = false)
    @NotNull(groups = CreateUser.class)
    private String password;

    @Column(name = "biografia", length = 255)
    private String biografia;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Dev dev;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private Empresa empresa;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Noticia> noticias = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Comunidade> comunidades = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "user_profiles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "profile", length = 50, nullable = false, columnDefinition = "VARCHAR(50)")
    @JsonProperty(access = Access.WRITE_ONLY)
    private Set<ProfileEnum> profiles = new HashSet<>();

    public User(Long id, String nome, String username, String email, String password, String biografia) {
        this.id = id;
        this.nome = nome;
        this.username = username;
        this.email = email;
        this.password = password;
        this.biografia = biografia;
    }

    public void addProfile(ProfileEnum profileEnum) {
        if (this.profiles == null) {
            this.profiles = new HashSet<>();
        }
        this.profiles.add(profileEnum);
    }
}
