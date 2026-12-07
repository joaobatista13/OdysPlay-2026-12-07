package com.aluno.projetoPro01.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.aluno.projetoPro01.repositories.ComunidadeRepository;
import com.aluno.projetoPro01.repositories.DevRepository;
import com.aluno.projetoPro01.repositories.EmpresaRepository;
import com.aluno.projetoPro01.repositories.GameRepository;
import com.aluno.projetoPro01.repositories.NoticiaRepository;
import com.aluno.projetoPro01.repositories.OfertaEmpregoRepository;
import com.aluno.projetoPro01.repositories.ProjetoRepository;

@Component("ownedResourceAuthorization")
public class OwnedResourceAuthorization {

    private final NoticiaRepository noticiaRepository;
    private final ComunidadeRepository comunidadeRepository;
    private final DevRepository devRepository;
    private final EmpresaRepository empresaRepository;
    private final GameRepository gameRepository;
    private final ProjetoRepository projetoRepository;
    private final OfertaEmpregoRepository ofertaEmpregoRepository;

    public OwnedResourceAuthorization(
            NoticiaRepository noticiaRepository,
            ComunidadeRepository comunidadeRepository,
            DevRepository devRepository,
            EmpresaRepository empresaRepository,
            GameRepository gameRepository,
            ProjetoRepository projetoRepository,
            OfertaEmpregoRepository ofertaEmpregoRepository) {
        this.noticiaRepository = noticiaRepository;
        this.comunidadeRepository = comunidadeRepository;
        this.devRepository = devRepository;
        this.empresaRepository = empresaRepository;
        this.gameRepository = gameRepository;
        this.projetoRepository = projetoRepository;
        this.ofertaEmpregoRepository = ofertaEmpregoRepository;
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

    public boolean ownsDev(Long devId) {
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && devId != null
                && devRepository.findById(devId)
                        .map(dev -> dev.getUser() != null && currentUserId.equals(dev.getUser().getId()))
                        .orElse(false);
    }

    public boolean ownsEmpresa(Long empresaId) {
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && empresaId != null
                && empresaRepository.findById(empresaId)
                        .map(emp -> emp.getUser() != null && currentUserId.equals(emp.getUser().getId()))
                        .orElse(false);
    }

    public boolean ownsGame(Long gameId) {
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && gameId != null
                && gameRepository.findById(gameId)
                        .map(game -> game.getEmpresa() != null
                                && game.getEmpresa().getUser() != null
                                && currentUserId.equals(game.getEmpresa().getUser().getId()))
                        .orElse(false);
    }

    public boolean ownsProjeto(Long projetoId) {
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && projetoId != null
                && projetoRepository.findById(projetoId)
                        .map(p -> p.getDev() != null
                                && p.getDev().getUser() != null
                                && currentUserId.equals(p.getDev().getUser().getId()))
                        .orElse(false);
    }

    public boolean ownsOferta(Long ofertaId) {
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && ofertaId != null
                && ofertaEmpregoRepository.findById(ofertaId)
                        .map(o -> o.getEmpresa() != null
                                && o.getEmpresa().getUser() != null
                                && currentUserId.equals(o.getEmpresa().getUser().getId()))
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
