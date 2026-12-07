package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Dev;
import com.aluno.projetoPro01.models.Game;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.repositories.DevRepository;
import com.aluno.projetoPro01.repositories.GameJamInscricaoRepository;
import com.aluno.projetoPro01.repositories.GameRepository;
import com.aluno.projetoPro01.repositories.CandidaturaRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class DevService {

    @Autowired
    private DevRepository devRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private GameJamInscricaoRepository gameJamInscricaoRepository;

    @Autowired
    private CandidaturaRepository candidaturaRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    public Dev findById(Long id) {
        return this.devRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Desenvolvedor não encontrado com ID: " + id));
    }

    public Dev findByUserIdOrThrow(Long userId) {
        return this.devRepository.findByUser_Id(userId).orElseThrow(() ->
                new AuthorizationException("Você precisa possuir um perfil Dev cadastrado para realizar esta operação."));
    }

    public List<Dev> findAll() {
        return this.devRepository.findAll();
    }

    @Transactional
    public Dev create(Dev obj) {
        var authUser = userService.authenticated();
        Long targetUserId = obj.getIdUsuario();
        final Long resolvedUserId = (targetUserId == null) ? authUser.getId() : targetUserId;
        if (!userService.isAdmin() && !resolvedUserId.equals(authUser.getId())) {
            throw new AuthorizationException("Você só pode criar um perfil Dev para sua própria conta.");
        }

        User user = this.userRepository.findById(resolvedUserId).orElseThrow(() ->
                new EntityNotFoundException("Usuário não encontrado com ID: " + resolvedUserId));

        if (this.devRepository.findByUser_Id(user.getId()).isPresent()) {
            throw new IllegalStateException("Esta conta já possui um perfil Dev cadastrado.");
        }
        if (obj.getEspecialidade() == null || obj.getEspecialidade().isBlank()) {
            throw new IllegalArgumentException("Especialidade do desenvolvedor é obrigatória.");
        }
        if (obj.getDataNascimento() != null && !obj.getDataNascimento().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("A data de nascimento deve ser anterior à data atual.");
        }

        obj.setId(null);
        obj.setUser(user);
        String resolvedStatus = (obj.getStatus() == null || obj.getStatus().isBlank())
                ? "DISPONIVEL"
                : normalizeAndValidateDevStatus(obj.getStatus());
        obj.setStatus(resolvedStatus);
        Dev saved = this.devRepository.save(obj);

        user.addProfile(ProfileEnum.DEV);
        user.setDev(saved);
        this.userRepository.save(user);

        notificacaoService.criar(
                user,
                "Perfil Dev ativado",
                "Seu perfil de Desenvolvedor foi criado com sucesso. Agora você pode divulgar projetos, inscrever-se em Game Jams e candidatar-se a vagas!",
                TipoNotificacaoEnum.SUCESSO,
                "SISTEMA",
                "perfil.html"
        );
        return saved;
    }

    @Transactional
    public Dev update(Dev obj) {
        if (obj.getId() == null) {
            throw new EntityNotFoundException("ID do desenvolvedor não fornecido para atualização.");
        }
        Dev existing = findById(obj.getId());
        userService.validateOwnerOrAdmin(existing.getIdUsuario());

        if (obj.getEspecialidade() != null && !obj.getEspecialidade().isBlank()) {
            existing.setEspecialidade(obj.getEspecialidade().trim());
        }
        if (obj.getDataNascimento() != null) {
            if (!obj.getDataNascimento().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("A data de nascimento deve ser anterior à data atual.");
            }
            existing.setDataNascimento(obj.getDataNascimento());
        }
        if (obj.getStatus() != null && !obj.getStatus().isBlank()) {
            existing.setStatus(normalizeAndValidateDevStatus(obj.getStatus()));
        }
        if (obj.getGithubUrl() != null) {
            existing.setGithubUrl(obj.getGithubUrl().trim());
        }
        if (obj.getBiografia() != null) {
            existing.setBiografia(obj.getBiografia().trim());
        }
        return this.devRepository.save(existing);
    }

    public static String normalizeAndValidateDevStatus(String status) {
        String s = status.trim().toUpperCase();
        if (!"DISPONIVEL".equals(s) && !"CONTRATADO".equals(s) && !"FREELANCER".equals(s)) {
            throw new IllegalArgumentException("Status do Dev inválido. Utilize: DISPONIVEL, CONTRATADO ou FREELANCER.");
        }
        return s;
    }

    @Transactional
    public void delete(Long id) {
        Dev dev = findById(id);
        userService.validateOwnerOrAdmin(dev.getIdUsuario());

        User user = dev.getUser();
        gameJamInscricaoRepository.deleteByDev_Id(id);
        candidaturaRepository.deleteByDev_Id(id);
        List<Game> games = gameRepository.findByDevId(id);
        games.forEach(g -> g.setDev(null));
        gameRepository.saveAll(games);

        if (user != null) {
            user.getProfiles().remove(ProfileEnum.DEV);
            user.setDev(null);
            userRepository.save(user);
        }
        this.devRepository.delete(dev);
    }

    public List<Game> findGamesByDevId(Long devId) {
        findById(devId);
        List<Game> direct = this.gameRepository.findByDevId(devId);
        List<Game> fromInscricoes = this.gameJamInscricaoRepository.findByDev_IdOrderByDataInscricaoDesc(devId)
                .stream()
                .map(i -> i.getGame())
                .toList();
        java.util.LinkedHashMap<Long, Game> merged = new java.util.LinkedHashMap<>();
        direct.forEach(g -> merged.put(g.getId(), g));
        fromInscricoes.forEach(g -> merged.put(g.getId(), g));
        return List.copyOf(merged.values());
    }
}
