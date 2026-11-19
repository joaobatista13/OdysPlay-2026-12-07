package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.repositories.ComunidadeRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.aluno.projetoPro01.projection.ComunidadeSummary;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ComunidadeService {

    @Autowired
    private ComunidadeRepository comunidadeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    public Comunidade findById(Long id) {
        Comunidade resource = this.comunidadeRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Comunidade não encontrada com ID: " + id));
        userService.validateOwnerOrAdmin(resource.getIdUsuario());
        return resource;
    }

    public List<Comunidade> findAll() {
        if (userService.isAdmin()) return this.comunidadeRepository.findAll();
        return this.comunidadeRepository.findByUser_Id(userService.authenticated().getId());
    }

    public List<ComunidadeSummary> findAllSummary() {
        if (userService.isAdmin()) return this.comunidadeRepository.findAllSummary();
        return this.comunidadeRepository.findSummaryByUserId(userService.authenticated().getId());
    }

    @Transactional
    public Comunidade create(Comunidade obj) {
        obj.setId(null);
        if (!userService.isAdmin()) {
            obj.setIdUsuario(userService.authenticated().getId());
        }
        if (obj.getIdUsuario() != null) {
            User user = this.userRepository.findById(obj.getIdUsuario()).orElseThrow(() ->
                    new EntityNotFoundException("Usuário não encontrado com ID: " + obj.getIdUsuario()));
            obj.setUser(user);
        }
        if (obj.getDataCriacao() == null) {
            obj.setDataCriacao(LocalDateTime.now());
        }
        return this.comunidadeRepository.save(obj);
    }

    @Transactional
    public Comunidade update(Comunidade obj) {
        if (obj.getId() == null) {
            throw new EntityNotFoundException("ID da comunidade não fornecido para atualização.");
        }
        Comunidade existing = findById(obj.getId());
        if (obj.getNome() != null) {
            existing.setNome(obj.getNome());
        }
        if (obj.getRegras() != null) {
            existing.setRegras(obj.getRegras());
        }
        if (obj.getDescricao() != null) {
            existing.setDescricao(obj.getDescricao());
        }
        if (obj.getDataCriacao() != null) {
            existing.setDataCriacao(obj.getDataCriacao());
        }
        if (obj.getTopicoPrincipal() != null) {
            existing.setTopicoPrincipal(obj.getTopicoPrincipal());
        }
        return this.comunidadeRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Comunidade comunidade = findById(id);
        this.comunidadeRepository.delete(comunidade);
    }
}
