package com.aluno.projetoPro01.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.repositories.UserRepository;
import com.aluno.projetoPro01.security.UserSpringSecurity;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = this.userRepository.findByUsername(username)
                .orElseGet(() -> this.userRepository.findByEmail(username)
                        .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + username)));

        return new UserSpringSecurity(
                user.getId(), user.getUsername(), user.getEmail(), user.getPassword(), user.getProfiles());
    }
}
