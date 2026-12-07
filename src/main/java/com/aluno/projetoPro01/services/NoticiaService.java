package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.ComentarioResponseDTO;
import com.aluno.projetoPro01.dto.NoticiaResponseDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Comentario;
import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.models.CurtidaNoticia;
import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.projection.NoticiaSummary;
import com.aluno.projetoPro01.repositories.ComentarioRepository;
import com.aluno.projetoPro01.repositories.ComunidadeMembroRepository;
import com.aluno.projetoPro01.repositories.ComunidadeRepository;
import com.aluno.projetoPro01.repositories.CurtidaNoticiaRepository;
import com.aluno.projetoPro01.repositories.NoticiaRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NoticiaService {

    private static final List<String> NEWS_CATEGORIES = List.of("NOVIDADES", "ATUALIZACOES", "LANCAMENTOS");

    @Autowired
    private NoticiaRepository noticiaRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ComunidadeRepository comunidadeRepository;

    @Autowired
    private ComunidadeMembroRepository comunidadeMembroRepository;

    @Autowired
    private CurtidaNoticiaRepository curtidaNoticiaRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    public Noticia findById(Long id) {
        return this.noticiaRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Publicação/Notícia não encontrada com ID: " + id));
    }

    @Transactional(readOnly = true)
    public NoticiaResponseDTO findByIdDto(Long id) {
        Noticia n = findById(id);
        return toDto(n, userService.authenticated().getId());
    }

    @Transactional(readOnly = true)
    public List<Noticia> findAll() {
        return this.noticiaRepository.findAllByOrderByDataPublicacaoDesc();
    }

    @Transactional(readOnly = true)
    public List<NoticiaResponseDTO> findFiltered(String categoria, Long comunidadeId, String termo) {
        Long currentUserId = userService.authenticated().getId();
        String normalizedCat = (categoria != null && !categoria.isBlank()) ? categoria.trim().toUpperCase() : null;
        String normalizedTerm = (termo != null && !termo.isBlank()) ? termo.trim() : null;

        List<Noticia> items;
        if ("NOTICIAS".equals(normalizedCat)) {
            items = noticiaRepository.findByCategoriaInIgnoreCaseOrderByDataPublicacaoDesc(NEWS_CATEGORIES);
            if (comunidadeId != null) {
                items = items.stream().filter(n -> comunidadeId.equals(n.getIdComunidade())).toList();
            }
            if (normalizedTerm != null) {
                String q = normalizedTerm.toLowerCase();
                items = items.stream().filter(n ->
                        n.getTitulo().toLowerCase().contains(q)
                                || n.getConteudo().toLowerCase().contains(q)
                                || n.getAutor().toLowerCase().contains(q)).toList();
            }
        } else {
            items = noticiaRepository.searchFiltered(normalizedCat, comunidadeId, normalizedTerm);
        }

        return items.stream().map(n -> toDto(n, currentUserId)).toList();
    }

    @Transactional(readOnly = true)
    public List<NoticiaResponseDTO> findRecomendados() {
        User currentUser = userService.authenticatedUserEntity();
        Long currentUserId = currentUser.getId();

        Set<Long> myCommunityIds = comunidadeMembroRepository.findByUser_IdOrderByDataEntradaDesc(currentUserId)
                .stream()
                .map(m -> m.getComunidade().getId())
                .collect(Collectors.toSet());

        String devSpecialty = currentUser.getDev() != null && currentUser.getDev().getEspecialidade() != null
                ? currentUser.getDev().getEspecialidade().toLowerCase()
                : null;

        return noticiaRepository.findAllByOrderByDataPublicacaoDesc().stream()
                .map(n -> {
                    NoticiaResponseDTO dto = toDto(n, currentUserId);
                    long score = dto.likesCount() * 3 + dto.commentsCount() * 2;
                    if (n.getIdComunidade() != null && myCommunityIds.contains(n.getIdComunidade())) {
                        score += 5;
                    }
                    if (devSpecialty != null && (n.getTitulo().toLowerCase().contains(devSpecialty)
                            || n.getConteudo().toLowerCase().contains(devSpecialty))) {
                        score += 4;
                    }
                    if (!"POSTAGEM".equalsIgnoreCase(n.getCategoria())) {
                        score += 1;
                    }
                    return new ScoredNoticia(dto, score);
                })
                .sorted(Comparator.comparingLong(ScoredNoticia::score).reversed()
                        .thenComparing(s -> s.dto().dataPublicacao(), Comparator.reverseOrder()))
                .map(ScoredNoticia::dto)
                .toList();
    }

    private record ScoredNoticia(NoticiaResponseDTO dto, long score) {}

    @Transactional(readOnly = true)
    public List<NoticiaResponseDTO> findFavoritos() {
        Long currentUserId = userService.authenticated().getId();
        return curtidaNoticiaRepository.findByUser_IdOrderByDataCurtidaDesc(currentUserId).stream()
                .map(c -> toDto(c.getNoticia(), currentUserId))
                .toList();
    }

    public List<NoticiaSummary> findAllSummary() {
        return this.noticiaRepository.findAllSummary();
    }

    @Transactional
    public Noticia create(Noticia obj) {
        var auth = userService.authenticated();
        if (!userService.isAdmin()) {
            if (obj.getIdUsuario() != null && !obj.getIdUsuario().equals(auth.getId())) {
                throw new AuthorizationException("Você não pode criar publicação em nome de outro usuário.");
            }
            obj.setIdUsuario(auth.getId());
        } else if (obj.getIdUsuario() == null) {
            obj.setIdUsuario(auth.getId());
        }

        if (obj.getTitulo() == null || obj.getTitulo().isBlank()) {
            throw new IllegalArgumentException("Título da publicação é obrigatório.");
        }
        if (obj.getConteudo() == null || obj.getConteudo().isBlank()) {
            throw new IllegalArgumentException("Conteúdo da publicação é obrigatório.");
        }

        User user = this.userRepository.findById(obj.getIdUsuario()).orElseThrow(() ->
                new EntityNotFoundException("Usuário não encontrado com ID: " + obj.getIdUsuario()));

        obj.setId(null);
        obj.setTitulo(obj.getTitulo().trim());
        obj.setConteudo(obj.getConteudo().trim());
        obj.setUser(user);
        if (obj.getAutor() == null || obj.getAutor().isBlank()) {
            obj.setAutor(user.getNome());
        } else {
            obj.setAutor(obj.getAutor().trim());
        }
        if (obj.getCategoria() == null || obj.getCategoria().isBlank()) {
            obj.setCategoria("POSTAGEM");
        } else {
            obj.setCategoria(obj.getCategoria().trim().toUpperCase());
        }
        if (obj.getIdComunidade() != null) {
            Comunidade com = comunidadeRepository.findById(obj.getIdComunidade()).orElseThrow(() ->
                    new EntityNotFoundException("Comunidade não encontrada com ID: " + obj.getIdComunidade()));
            obj.setComunidade(com);
        } else {
            obj.setComunidade(null);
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
        userService.validateOwnerOrAdmin(existing.getIdUsuario());

        if (obj.getTitulo() != null && !obj.getTitulo().isBlank()) {
            existing.setTitulo(obj.getTitulo().trim());
        }
        if (obj.getAutor() != null && !obj.getAutor().isBlank()) {
            existing.setAutor(obj.getAutor().trim());
        }
        if (obj.getConteudo() != null && !obj.getConteudo().isBlank()) {
            existing.setConteudo(obj.getConteudo().trim());
        }
        if (obj.getDataPublicacao() != null) {
            existing.setDataPublicacao(obj.getDataPublicacao());
        }
        if (obj.getCategoria() != null && !obj.getCategoria().isBlank()) {
            existing.setCategoria(obj.getCategoria().trim().toUpperCase());
        }
        return this.noticiaRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Noticia noticia = findById(id);
        userService.validateOwnerOrAdmin(noticia.getIdUsuario());
        curtidaNoticiaRepository.deleteByNoticia_Id(id);
        comentarioRepository.deleteByNoticia_Id(id);
        this.noticiaRepository.delete(noticia);
    }

    @Transactional
    public NoticiaResponseDTO toggleCurtida(Long noticiaId) {
        User currentUser = userService.authenticatedUserEntity();
        Noticia noticia = findById(noticiaId);

        var existing = curtidaNoticiaRepository.findByUser_IdAndNoticia_Id(currentUser.getId(), noticiaId);
        if (existing.isPresent()) {
            curtidaNoticiaRepository.delete(existing.get());
        } else {
            CurtidaNoticia curtida = new CurtidaNoticia();
            curtida.setUser(currentUser);
            curtida.setNoticia(noticia);
            curtida.setDataCurtida(LocalDateTime.now());
            curtidaNoticiaRepository.save(curtida);

            if (noticia.getUser() != null && !noticia.getUser().getId().equals(currentUser.getId())) {
                notificacaoService.criar(
                        noticia.getUser(),
                        "Nova curtida na sua publicação",
                        currentUser.getNome() + " (@" + currentUser.getUsername() + ") curtiu \"" + noticia.getTitulo() + "\".",
                        TipoNotificacaoEnum.INFORMATIVO,
                        "CURTIDA",
                        "post.html?id=" + noticia.getId()
                );
            }
        }

        return toDto(noticia, currentUser.getId());
    }

    @Transactional(readOnly = true)
    public List<ComentarioResponseDTO> listarComentarios(Long noticiaId) {
        findById(noticiaId);
        return comentarioRepository.findByNoticia_IdOrderByDataCriacaoAsc(noticiaId)
                .stream()
                .map(ComentarioResponseDTO::from)
                .toList();
    }

    @Transactional
    public ComentarioResponseDTO adicionarComentario(Long noticiaId, String conteudo) {
        if (conteudo == null || conteudo.isBlank()) {
            throw new IllegalArgumentException("O texto do comentário não pode estar vazio.");
        }
        User currentUser = userService.authenticatedUserEntity();
        Noticia noticia = findById(noticiaId);

        Comentario comentario = new Comentario();
        comentario.setNoticia(noticia);
        comentario.setUser(currentUser);
        comentario.setConteudo(conteudo.trim());
        comentario.setDataCriacao(LocalDateTime.now());
        Comentario saved = comentarioRepository.save(comentario);

        if (noticia.getUser() != null && !noticia.getUser().getId().equals(currentUser.getId())) {
            notificacaoService.criar(
                    noticia.getUser(),
                    "Novo comentário em \"" + noticia.getTitulo() + "\"",
                    currentUser.getNome() + " comentou: \"" + trunc(conteudo.trim(), 80) + "\"",
                    TipoNotificacaoEnum.INFORMATIVO,
                    "COMENTARIO",
                    "post.html?id=" + noticia.getId()
            );
        }

        return ComentarioResponseDTO.from(saved);
    }

    @Transactional
    public void removerComentario(Long noticiaId, Long comentarioId) {
        Comentario c = comentarioRepository.findById(comentarioId).orElseThrow(() ->
                new EntityNotFoundException("Comentário não encontrado com ID: " + comentarioId));
        if (!c.getNoticia().getId().equals(noticiaId)) {
            throw new IllegalArgumentException("Comentário não pertence à publicação informada.");
        }
        Long currentUserId = userService.authenticated().getId();
        boolean isCommentAuthor = c.getUser() != null && currentUserId.equals(c.getUser().getId());
        boolean isPostAuthor = c.getNoticia().getUser() != null && currentUserId.equals(c.getNoticia().getUser().getId());
        if (!isCommentAuthor && !isPostAuthor && !userService.isAdmin()) {
            throw new AuthorizationException("Você não tem permissão para excluir este comentário.");
        }
        comentarioRepository.delete(c);
    }

    public NoticiaResponseDTO toDto(Noticia n, Long currentUserId) {
        long likes = curtidaNoticiaRepository.countByNoticia_Id(n.getId());
        long comments = comentarioRepository.countByNoticia_Id(n.getId());
        boolean liked = currentUserId != null
                && curtidaNoticiaRepository.existsByUser_IdAndNoticia_Id(currentUserId, n.getId());
        return NoticiaResponseDTO.from(n, likes, comments, liked);
    }

    private String trunc(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }
}
