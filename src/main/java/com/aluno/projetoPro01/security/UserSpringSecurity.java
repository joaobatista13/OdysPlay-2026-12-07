package com.aluno.projetoPro01.security;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.aluno.projetoPro01.models.enums.ProfileEnum;

import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Getter
public class UserSpringSecurity implements UserDetails {

    private Long id;
    private String username;
    private String email;
    private String password;
    private Set<ProfileEnum> profiles;
    private Collection<? extends GrantedAuthority> authorities;

    public UserSpringSecurity(Long id, String username, String password, Set<ProfileEnum> profileEnums) {
        this(id, username, null, password, profileEnums);
    }

    public UserSpringSecurity(Long id, String username, String email, String password, Set<ProfileEnum> profileEnums) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.profiles = profileEnums != null ? profileEnums : Set.of();
        this.authorities = this.profiles.stream()
                .map(x -> new SimpleGrantedAuthority(x.getDescription()))
                .collect(Collectors.toList());
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    public boolean hasRole(ProfileEnum profileEnum) {
        if (this.profiles != null && this.profiles.contains(profileEnum)) {
            return true;
        }
        return getAuthorities() != null && getAuthorities().contains(new SimpleGrantedAuthority(profileEnum.getDescription()));
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }
}
