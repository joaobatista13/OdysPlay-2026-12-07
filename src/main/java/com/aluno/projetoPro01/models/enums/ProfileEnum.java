package com.aluno.projetoPro01.models.enums;

import java.util.Objects;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum ProfileEnum {

    ADMIN(1, "ROLE_ADMIN"),
    USER(2, "ROLE_USER"),
    DEV(3, "ROLE_DEV"),
    EMPRESA(4, "ROLE_EMPRESA");

    private final Integer code;
    private final String description;

    public static ProfileEnum toEnum(Integer code) {
        if (Objects.isNull(code)) {
            return null;
        }
        for (ProfileEnum x : ProfileEnum.values()) {
            if (code.equals(x.getCode())) {
                return x;
            }
        }
        throw new IllegalArgumentException("Invalid code: " + code);
    }

    public static ProfileEnum fromNameOrRole(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase();
        if ("GAMER".equals(normalized)) {
            return USER;
        }
        for (ProfileEnum x : ProfileEnum.values()) {
            if (x.name().equals(normalized) || x.getDescription().equals(normalized)) {
                return x;
            }
        }
        throw new IllegalArgumentException("Perfil inválido: " + value);
    }

    public Integer getCodigo() {
        return this.code;
    }

    public String getDescricao() {
        return this.description;
    }
}
