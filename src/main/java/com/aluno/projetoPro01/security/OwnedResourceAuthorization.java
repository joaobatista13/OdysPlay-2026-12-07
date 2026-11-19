package com.aluno.projetoPro01.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.aluno.projetoPro01.repositories.ComunidadeRepository;
import com.aluno.projetoPro01.repositories.NoticiaRepository;

@Component("ownedResourceAuthorization")
public class OwnedResourceAuthorization {

    private final NoticiaRepository noticiaRepository;
    private final ComunidadeRepository comunidadeRepository;

    public OwnedResourceAuthorization(
            NoticiaRepository noticiaRepository,
            ComunidadeRepository comunidadeRepository) {
        this.noticiaRepository = noticiaRepository;
        this.comunidadeRepository = comunidadeRepository;
    }

    public boolean canCreateForUser(Long ownerId) {
        return ownerId != null && ownerId.equals(getCurrentUserId());
    }

    public boolean ownsNoticia(Long noticiaId) {
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && noticiaId != null
                && noticiaRepository.findById(noticiaId)
                        .map(noticia -> noticia.getUser() != null
                                && currentUserId.equals(noticia.getUser().getId()))
                        .orElse(false);
    }

    public boolean ownsComunidade(Long comunidadeId) {
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && comunidadeId != null
                && comunidadeRepository.findById(comunidadeId)
                        .map(comunidade -> comunidade.getUser() != null
                                && currentUserId.equals(comunidade.getUser().getId()))
                        .orElse(false);
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserSpringSecurity user)) {
            return null;
        }
        return user.getId();
    }
}
