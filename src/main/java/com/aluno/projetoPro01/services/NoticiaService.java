package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.repositories.NoticiaRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.aluno.projetoPro01.projection.NoticiaSummary;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NoticiaService {

    @Autowired
    private NoticiaRepository noticiaRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    public Noticia findById(Long id) {
        Noticia resource = this.noticiaRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Notícia não encontrada com ID: " + id));
        userService.validateOwnerOrAdmin(resource.getIdUsuario());
        return resource;
    }

    public List<Noticia> findAll() {
        if (userService.isAdmin()) return this.noticiaRepository.findAll();
        return this.noticiaRepository.findByUser_Id(userService.authenticated().getId());
    }

    public List<NoticiaSummary> findAllSummary() {
        if (userService.isAdmin()) return this.noticiaRepository.findAllSummary();
        return this.noticiaRepository.findSummaryByUserId(userService.authenticated().getId());
    }

    @Transactional
    public Noticia create(Noticia obj) {
        obj.setId(null);
        if (!userService.isAdmin()) {
            obj.setIdUsuario(userService.authenticated().getId());
        }
        if (obj.getIdUsuario() != null) {
            User user = this.userRepository.findById(obj.getIdUsuario()).orElseThrow(() ->
                    new EntityNotFoundException("Usuário não encontrado com ID: " + obj.getIdUsuario()));
            obj.setUser(user);
        }
        if (obj.getDataPublicacao() == null) {
            obj.setDataPublicacao(LocalDateTime.now());
        }
        return this.noticiaRepository.save(obj);
    }

    @Transactional
    public Noticia update(Noticia obj) {
        if (obj.getId() == null) {
            throw new EntityNotFoundException("ID da notícia não fornecido para atualização.");
        }
        Noticia existing = findById(obj.getId());
        if (obj.getTitulo() != null) {
            existing.setTitulo(obj.getTitulo());
        }
        if (obj.getAutor() != null) {
            existing.setAutor(obj.getAutor());
        }
        if (obj.getConteudo() != null) {
            existing.setConteudo(obj.getConteudo());
        }
        if (obj.getDataPublicacao() != null) {
            existing.setDataPublicacao(obj.getDataPublicacao());
        }
        if (obj.getCategoria() != null) {
            existing.setCategoria(obj.getCategoria());
        }
        return this.noticiaRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Noticia noticia = findById(id);
        this.noticiaRepository.delete(noticia);
    }
}
