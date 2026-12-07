package com.aluno.projetoPro01.security;

import java.util.Collection;
import java.util.HashSet;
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
    private Set<ProfileEnum> availableProfiles;
    private ProfileEnum activeProfile;
    private Collection<? extends GrantedAuthority> authorities;

    public UserSpringSecurity(Long id, String username, String password, Set<ProfileEnum> profileEnums) {
        this(id, username, null, password, profileEnums, null);
    }

    public UserSpringSecurity(Long id, String username, String email, String password, Set<ProfileEnum> profileEnums) {
        this(id, username, email, password, profileEnums, null);
    }

    public UserSpringSecurity(
            Long id,
            String username,
            String email,
            String password,
            Set<ProfileEnum> profileEnums,
            ProfileEnum activeProfile) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.availableProfiles = profileEnums != null ? Set.copyOf(profileEnums) : Set.of();
        this.activeProfile = activeProfile;

        if (activeProfile != null && this.availableProfiles.contains(activeProfile)) {
            if (activeProfile == ProfileEnum.ADMIN) {
                Set<ProfileEnum> adminSet = new HashSet<>(this.availableProfiles);
                adminSet.add(ProfileEnum.ADMIN);
                adminSet.add(ProfileEnum.USER);
                this.profiles = Set.copyOf(adminSet);
            } else {
                this.profiles = Set.of(activeProfile);
            }
        } else {
            this.profiles = this.availableProfiles;
        }

        this.authorities = this.profiles.stream()
                .map(x -> new SimpleGrantedAuthority(x.getDescription()))
                .collect(Collectors.toList());
    }

    public UserSpringSecurity scopedTo(ProfileEnum targetActiveProfile) {
        return new UserSpringSecurity(
                this.id, this.username, this.email, this.password, this.availableProfiles, targetActiveProfile);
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
