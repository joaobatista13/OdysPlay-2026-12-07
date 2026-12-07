package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.repositories.UserRepository;
import com.aluno.projetoPro01.security.UserSpringSecurity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = this.userRepository.findByUsername(username)
                .orElseGet(() -> this.userRepository.findByEmail(username)
                        .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + username)));

        Set<ProfileEnum> effectiveProfiles = new HashSet<>();
        if (user.getProfiles() != null) {
            effectiveProfiles.addAll(user.getProfiles());
        }
        if (effectiveProfiles.isEmpty()) {
            effectiveProfiles.add(ProfileEnum.USER);
        }
        if (user.getDev() != null) {
            effectiveProfiles.add(ProfileEnum.DEV);
        }
        if (user.getEmpresa() != null) {
            effectiveProfiles.add(ProfileEnum.EMPRESA);
        }

        return new UserSpringSecurity(
                user.getId(), user.getUsername(), user.getEmail(), user.getPassword(), effectiveProfiles);
    }
}
