package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.ProjetoResponseDTO;
import com.aluno.projetoPro01.dto.ProjetoResponseDTO.ProjetoCreateDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Dev;
import com.aluno.projetoPro01.models.Projeto;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.repositories.DevRepository;
import com.aluno.projetoPro01.repositories.ProjetoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProjetoService {

    @Autowired
    private ProjetoRepository projetoRepository;

    @Autowired
    private DevRepository devRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    @Transactional(readOnly = true)
    public List<ProjetoResponseDTO> listarTodos() {
        return projetoRepository.findAllByOrderByDataCriacaoDesc().stream()
                .map(ProjetoResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjetoResponseDTO> listarPorDev(Long devId) {
        return projetoRepository.findByDev_IdOrderByDataCriacaoDesc(devId).stream()
                .map(ProjetoResponseDTO::from)
                .toList();
    }

    @Transactional
    public ProjetoResponseDTO criar(ProjetoCreateDTO dto) {
        var auth = userService.authenticated();
        if (!auth.hasRole(ProfileEnum.DEV) && !auth.hasRole(ProfileEnum.ADMIN)) {
            throw new AuthorizationException("Apenas perfis Dev ativos podem divulgar projetos.");
        }
        Dev dev = devRepository.findByUser_Id(auth.getId()).orElseThrow(() ->
                new AuthorizationException("Você precisa possuir um perfil Dev cadastrado para criar projetos."));

        Projeto p = new Projeto();
        p.setDev(dev);
        p.setNomeJogo(dto.nomeJogo().trim());
        p.setSinopse(dto.sinopse().trim());
        p.setGeneros(dto.generos().trim());
        p.setTags(dto.tags() != null ? dto.tags().trim() : null);
        p.setLinkProjeto(dto.linkProjeto() != null ? dto.linkProjeto().trim() : null);
        p.setDataCriacao(LocalDateTime.now());
        Projeto saved = projetoRepository.save(p);

        notificacaoService.criar(
                dev.getUser(),
                "Projeto publicado",
                "Seu projeto \"" + saved.getNomeJogo() + "\" foi adicionado ao seu portfólio Dev.",
                TipoNotificacaoEnum.SUCESSO,
                "SISTEMA",
                "perfil.html"
        );
        return ProjetoResponseDTO.from(saved);
    }

    @Transactional
    public void excluir(Long projetoId) {
        Projeto p = projetoRepository.findById(projetoId).orElseThrow(() ->
                new EntityNotFoundException("Projeto não encontrado com ID: " + projetoId));
        var auth = userService.authenticated();
        boolean isOwner = p.getDev() != null && p.getDev().getUser() != null
                && p.getDev().getUser().getId().equals(auth.getId());
        if (!isOwner && !auth.hasRole(ProfileEnum.ADMIN)) {
            throw new AuthorizationException("Você não tem permissão para remover este projeto.");
        }
        projetoRepository.delete(p);
    }
}
