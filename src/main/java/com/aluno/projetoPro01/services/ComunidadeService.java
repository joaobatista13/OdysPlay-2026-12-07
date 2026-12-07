package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.ComunidadeResponseDTO;
import com.aluno.projetoPro01.dto.UserResponseDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.models.ComunidadeMembro;
import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.projection.ComunidadeSummary;
import com.aluno.projetoPro01.repositories.ComunidadeMembroRepository;
import com.aluno.projetoPro01.repositories.ComunidadeRepository;
import com.aluno.projetoPro01.repositories.NoticiaRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ComunidadeService {

    @Autowired
    private ComunidadeRepository comunidadeRepository;

    @Autowired
    private ComunidadeMembroRepository comunidadeMembroRepository;

    @Autowired
    private NoticiaRepository noticiaRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    public Comunidade findById(Long id) {
        return this.comunidadeRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Comunidade não encontrada com ID: " + id));
    }

    @Transactional(readOnly = true)
    public ComunidadeResponseDTO findByIdDto(Long id) {
        Comunidade c = findById(id);
        return toDto(c, userService.authenticated().getId());
    }

    @Transactional(readOnly = true)
    public List<Comunidade> findAll() {
        return this.comunidadeRepository.findAllByOrderByDataCriacaoDesc();
    }

    @Transactional(readOnly = true)
    public List<ComunidadeResponseDTO> findFiltered(String topico, String termo) {
        Long currentUserId = userService.authenticated().getId();
        String normTopico = (topico != null && !topico.isBlank()) ? topico.trim() : null;
        String normTerm = (termo != null && !termo.isBlank()) ? termo.trim() : null;
        return this.comunidadeRepository.searchFiltered(normTopico, normTerm)
                .stream()
                .map(c -> toDto(c, currentUserId))
                .toList();
    }

    public List<ComunidadeSummary> findAllSummary() {
        return this.comunidadeRepository.findAllSummary();
    }

    @Transactional
    public Comunidade create(Comunidade obj) {
        var auth = userService.authenticated();
        if (!userService.isAdmin()) {
            if (obj.getIdUsuario() != null && !obj.getIdUsuario().equals(auth.getId())) {
                throw new AuthorizationException("Você não pode criar comunidade em nome de outro usuário.");
            }
            obj.setIdUsuario(auth.getId());
        } else if (obj.getIdUsuario() == null) {
            obj.setIdUsuario(auth.getId());
        }

        if (obj.getNome() == null || obj.getNome().isBlank()) {
            throw new IllegalArgumentException("Nome da comunidade é obrigatório.");
        }
        if (obj.getDescricao() == null || obj.getDescricao().isBlank()) {
            throw new IllegalArgumentException("Descrição da comunidade é obrigatória.");
        }
        if (obj.getTopicoPrincipal() == null || obj.getTopicoPrincipal().isBlank()) {
            throw new IllegalArgumentException("Tópico principal da comunidade é obrigatório.");
        }
        String nomeLimpo = obj.getNome().trim();
        if (this.comunidadeRepository.findByNome(nomeLimpo).isPresent()) {
            throw new IllegalStateException("Já existe uma comunidade com esse nome.");
        }

        User user = this.userRepository.findById(obj.getIdUsuario()).orElseThrow(() ->
                new EntityNotFoundException("Usuário não encontrado com ID: " + obj.getIdUsuario()));

        obj.setId(null);
        obj.setNome(nomeLimpo);
        obj.setDescricao(obj.getDescricao().trim());
        obj.setTopicoPrincipal(obj.getTopicoPrincipal().trim());
        obj.setUser(user);
        if (obj.getDataCriacao() == null) {
            obj.setDataCriacao(LocalDateTime.now());
        }
        Comunidade saved = this.comunidadeRepository.save(obj);

        ComunidadeMembro criadorMembro = new ComunidadeMembro();
        criadorMembro.setComunidade(saved);
        criadorMembro.setUser(user);
        criadorMembro.setDataEntrada(LocalDateTime.now());
        comunidadeMembroRepository.save(criadorMembro);

        notificacaoService.criar(
                user,
                "Comunidade criada",
                "A comunidade \"" + saved.getNome() + "\" foi criada com sucesso.",
                TipoNotificacaoEnum.SUCESSO,
                "COMUNIDADE",
                "comunidade.html?id=" + saved.getId()
        );

        return saved;
    }

    @Transactional
    public Comunidade update(Comunidade obj) {
        if (obj.getId() == null) {
            throw new EntityNotFoundException("ID da comunidade não fornecido para atualização.");
        }
        Comunidade existing = findById(obj.getId());
        userService.validateOwnerOrAdmin(existing.getIdUsuario());

        if (obj.getNome() != null && !obj.getNome().isBlank()) {
            String novoNome = obj.getNome().trim();
            this.comunidadeRepository.findByNome(novoNome)
                    .filter(c -> !c.getId().equals(existing.getId()))
                    .ifPresent(c -> {
                        throw new IllegalStateException("Já existe uma comunidade com esse nome.");
                    });
            existing.setNome(novoNome);
        }
        if (obj.getRegras() != null) {
            existing.setRegras(obj.getRegras().trim());
        }
        if (obj.getDescricao() != null && !obj.getDescricao().isBlank()) {
            existing.setDescricao(obj.getDescricao().trim());
        }
        if (obj.getDataCriacao() != null) {
            existing.setDataCriacao(obj.getDataCriacao());
        }
        if (obj.getTopicoPrincipal() != null && !obj.getTopicoPrincipal().isBlank()) {
            existing.setTopicoPrincipal(obj.getTopicoPrincipal().trim());
        }
        return this.comunidadeRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Comunidade comunidade = findById(id);
        userService.validateOwnerOrAdmin(comunidade.getIdUsuario());

        List<Noticia> posts = noticiaRepository.findByComunidade_IdOrderByDataPublicacaoDesc(id);
        for (Noticia p : posts) {
            p.setComunidade(null);
        }
        noticiaRepository.saveAll(posts);

        comunidadeMembroRepository.deleteByComunidade_Id(id);
        this.comunidadeRepository.delete(comunidade);
    }

    @Transactional
    public ComunidadeResponseDTO entrar(Long comunidadeId) {
        User user = userService.authenticatedUserEntity();
        Comunidade comunidade = findById(comunidadeId);

        if (!comunidadeMembroRepository.existsByComunidade_IdAndUser_Id(comunidadeId, user.getId())) {
            ComunidadeMembro membro = new ComunidadeMembro();
            membro.setComunidade(comunidade);
            membro.setUser(user);
            membro.setDataEntrada(LocalDateTime.now());
            comunidadeMembroRepository.save(membro);

            notificacaoService.criar(
                    user,
                    "Inscrição em comunidade",
                    "Você agora participa da comunidade \"" + comunidade.getNome() + "\".",
                    TipoNotificacaoEnum.SUCESSO,
                    "COMUNIDADE",
                    "comunidade.html?id=" + comunidade.getId()
            );

            if (comunidade.getUser() != null && !comunidade.getUser().getId().equals(user.getId())) {
                notificacaoService.criar(
                        comunidade.getUser(),
                        "Novo membro na comunidade",
                        user.getNome() + " (@" + user.getUsername() + ") entrou em \"" + comunidade.getNome() + "\".",
                        TipoNotificacaoEnum.INFORMATIVO,
                        "COMUNIDADE",
                        "comunidade.html?id=" + comunidade.getId()
                );
            }
        }
        return toDto(comunidade, user.getId());
    }

    @Transactional
    public ComunidadeResponseDTO sair(Long comunidadeId) {
        User user = userService.authenticatedUserEntity();
        Comunidade comunidade = findById(comunidadeId);

        comunidadeMembroRepository.findByComunidade_IdAndUser_Id(comunidadeId, user.getId())
                .ifPresent(comunidadeMembroRepository::delete);

        return toDto(comunidade, user.getId());
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> listarMembros(Long comunidadeId) {
        findById(comunidadeId);
        return comunidadeMembroRepository.findByComunidade_IdOrderByDataEntradaAsc(comunidadeId)
                .stream()
                .map(m -> {
                    User u = m.getUser();
                    return new UserResponseDTO(u.getId(), u.getNome(), u.getUsername(), null, u.getBiografia(), List.of());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComunidadeResponseDTO> listarParticipacoesDoUsuario(Long userId) {
        Long viewerId = userService.authenticated().getId();
        return comunidadeMembroRepository.findByUser_IdOrderByDataEntradaDesc(userId)
                .stream()
                .map(m -> toDto(m.getComunidade(), viewerId))
                .toList();
    }

    public ComunidadeResponseDTO toDto(Comunidade c, Long currentUserId) {
        long count = comunidadeMembroRepository.countByComunidade_Id(c.getId());
        boolean isMember = currentUserId != null
                && comunidadeMembroRepository.existsByComunidade_IdAndUser_Id(c.getId(), currentUserId);
        return ComunidadeResponseDTO.from(c, count, isMember);
    }
}
