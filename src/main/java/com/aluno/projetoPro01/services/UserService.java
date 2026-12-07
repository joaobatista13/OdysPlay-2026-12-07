package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.ComunidadeResponseDTO;
import com.aluno.projetoPro01.dto.DevResponseDTO;
import com.aluno.projetoPro01.dto.NoticiaResponseDTO;
import com.aluno.projetoPro01.dto.PerfilPublicoDTO;
import com.aluno.projetoPro01.dto.ProjetoResponseDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.repositories.CandidaturaRepository;
import com.aluno.projetoPro01.repositories.ComentarioRepository;
import com.aluno.projetoPro01.repositories.ComunidadeMembroRepository;
import com.aluno.projetoPro01.repositories.ComunidadeRepository;
import com.aluno.projetoPro01.repositories.CurtidaNoticiaRepository;
import com.aluno.projetoPro01.repositories.GameJamInscricaoRepository;
import com.aluno.projetoPro01.repositories.GameRepository;
import com.aluno.projetoPro01.repositories.NoticiaRepository;
import com.aluno.projetoPro01.repositories.NotificacaoRepository;
import com.aluno.projetoPro01.repositories.ProjetoRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import com.aluno.projetoPro01.security.UserSpringSecurity;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class UserService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NoticiaRepository noticiaRepository;

    @Autowired
    private ComunidadeRepository comunidadeRepository;

    @Autowired
    private CurtidaNoticiaRepository curtidaNoticiaRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private ComunidadeMembroRepository comunidadeMembroRepository;

    @Autowired
    private GameJamInscricaoRepository gameJamInscricaoRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private CandidaturaRepository candidaturaRepository;

    @Autowired
    private NotificacaoRepository notificacaoRepository;

    @Autowired
    private ProjetoRepository projetoRepository;

    public UserSpringSecurity authenticated() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserSpringSecurity)) {
            throw new AuthorizationException("Acesso negado!");
        }
        return (UserSpringSecurity) authentication.getPrincipal();
    }

    public User authenticatedUserEntity() {
        Long id = authenticated().getId();
        return this.userRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Usuário não encontrado com ID: " + id));
    }

    public void validateOwnerOrAdmin(Long ownerId) {
        UserSpringSecurity user = authenticated();
        if (!user.hasRole(ProfileEnum.ADMIN) && !user.getId().equals(ownerId)) {
            throw new AuthorizationException("Acesso negado!");
        }
    }

    public boolean isAdmin() {
        return authenticated().hasRole(ProfileEnum.ADMIN);
    }

    public User findById(Long id) {
        validateOwnerOrAdmin(id);
        return this.userRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Usuário não encontrado com ID: " + id));
    }

    public User findEntityById(Long id) {
        return this.userRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Usuário não encontrado com ID: " + id));
    }

    public List<User> findAll() {
        return this.userRepository.findAll();
    }

    @Transactional
    public User create(User obj) {
        if (obj.getNome() == null || obj.getNome().isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório.");
        }
        if (obj.getUsername() == null || obj.getUsername().isBlank()) {
            throw new IllegalArgumentException("Username é obrigatório.");
        }
        String normalizedUsername = obj.getUsername().trim();
        if (normalizedUsername.length() < 3 || normalizedUsername.length() > 50) {
            throw new IllegalArgumentException("Username deve ter entre 3 e 50 caracteres.");
        }
        if (obj.getEmail() == null || obj.getEmail().isBlank()) {
            throw new IllegalArgumentException("E-mail é obrigatório.");
        }
        String normalizedEmail = obj.getEmail().trim().toLowerCase();
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
        if (obj.getPassword() == null || obj.getPassword().length() < 6) {
            throw new IllegalArgumentException("A senha deve conter pelo menos 6 caracteres.");
        }

        if (this.userRepository.findByUsername(normalizedUsername).isPresent()) {
            throw new IllegalStateException("Já existe uma conta cadastrada com este username.");
        }
        if (this.userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalStateException("Já existe uma conta cadastrada com este e-mail.");
        }

        obj.setId(null);
        obj.setNome(obj.getNome().trim());
        obj.setUsername(normalizedUsername);
        obj.setEmail(normalizedEmail);
        obj.setPassword(this.passwordEncoder.encode(obj.getPassword()));
        obj.setProfiles(new HashSet<>(Set.of(ProfileEnum.USER)));
        return this.userRepository.save(obj);
    }

    @Transactional
    public User update(User obj) {
        if (obj.getId() == null) {
            throw new EntityNotFoundException("ID do usuário não fornecido para atualização.");
        }
        User existing = findById(obj.getId());
        if (obj.getNome() != null && !obj.getNome().isBlank()) {
            existing.setNome(obj.getNome().trim());
        }
        if (obj.getUsername() != null && !obj.getUsername().isBlank()) {
            String newUsername = obj.getUsername().trim();
            if (newUsername.length() < 3 || newUsername.length() > 50) {
                throw new IllegalArgumentException("Username deve ter entre 3 e 50 caracteres.");
            }
            this.userRepository.findByUsername(newUsername)
                    .filter(u -> !u.getId().equals(existing.getId()))
                    .ifPresent(u -> {
                        throw new IllegalStateException("Já existe uma conta cadastrada com este username.");
                    });
            existing.setUsername(newUsername);
        }
        if (obj.getEmail() != null && !obj.getEmail().isBlank()) {
            String newEmail = obj.getEmail().trim().toLowerCase();
            if (!EMAIL_PATTERN.matcher(newEmail).matches()) {
                throw new IllegalArgumentException("E-mail inválido.");
            }
            this.userRepository.findByEmail(newEmail)
                    .filter(u -> !u.getId().equals(existing.getId()))
                    .ifPresent(u -> {
                        throw new IllegalStateException("Já existe uma conta cadastrada com este e-mail.");
                    });
            existing.setEmail(newEmail);
        }
        if (obj.getPassword() != null && !obj.getPassword().isBlank()) {
            if (obj.getPassword().length() < 6) {
                throw new IllegalArgumentException("A senha deve conter pelo menos 6 caracteres.");
            }
            if (!this.passwordEncoder.matches(obj.getPassword(), existing.getPassword())) {
                existing.setPassword(this.passwordEncoder.encode(obj.getPassword()));
            }
        }
        if (obj.getBiografia() != null) {
            existing.setBiografia(obj.getBiografia());
        }
        return this.userRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        User user = findById(id);
        curtidaNoticiaRepository.deleteByUser_Id(id);
        comentarioRepository.deleteByUser_Id(id);
        comunidadeMembroRepository.deleteByUser_Id(id);
        notificacaoRepository.deleteByUser_Id(id);

        for (Noticia noticia : noticiaRepository.findByUser_Id(id)) {
            curtidaNoticiaRepository.deleteByNoticia_Id(noticia.getId());
            comentarioRepository.deleteByNoticia_Id(noticia.getId());
        }
        for (Comunidade com : comunidadeRepository.findByUserId(id)) {
            List<Noticia> posts = noticiaRepository.findByComunidade_IdOrderByDataPublicacaoDesc(com.getId());
            for (Noticia p : posts) {
                p.setComunidade(null);
            }
            noticiaRepository.saveAll(posts);
            comunidadeMembroRepository.deleteByComunidade_Id(com.getId());
        }
        if (user.getDev() != null) {
            Long devId = user.getDev().getId();
            gameJamInscricaoRepository.deleteByDev_Id(devId);
            candidaturaRepository.deleteByDev_Id(devId);
            var games = gameRepository.findByDevId(devId);
            games.forEach(g -> g.setDev(null));
            gameRepository.saveAll(games);
        }
        if (user.getEmpresa() != null) {
            Long empId = user.getEmpresa().getId();
            var games = gameRepository.findByEmpresaId(empId);
            games.forEach(g -> g.setEmpresa(null));
            gameRepository.saveAll(games);
        }
        this.userRepository.delete(user);
    }

    public List<Noticia> findNoticiasByUserId(Long id) {
        findById(id);
        return this.noticiaRepository.findByUser_IdOrderByDataPublicacaoDesc(id);
    }

    public List<Comunidade> findComunidadesByUserId(Long id) {
        findById(id);
        return this.comunidadeRepository.findByUserId(id);
    }

    public Set<ProfileEnum> resolveAvailableProfiles(User user) {
        Set<ProfileEnum> profiles = new HashSet<>();
        if (user.getProfiles() != null) {
            profiles.addAll(user.getProfiles());
        }
        profiles.add(ProfileEnum.USER);
        if (user.getDev() != null) {
            profiles.add(ProfileEnum.DEV);
        }
        if (user.getEmpresa() != null) {
            profiles.add(ProfileEnum.EMPRESA);
        }
        return profiles;
    }

    @Transactional(readOnly = true)
    public PerfilPublicoDTO buildPublicProfile(Long userId) {
        User target = findEntityById(userId);
        Long viewerId = authenticated().getId();

        List<String> available = resolveAvailableProfiles(target).stream()
                .map(Enum::name)
                .sorted()
                .toList();

        DevResponseDTO devDTO = target.getDev() != null ? DevResponseDTO.from(target.getDev()) : null;
        PerfilPublicoDTO.EmpresaPublicaDTO empresaDTO = target.getEmpresa() != null
                ? new PerfilPublicoDTO.EmpresaPublicaDTO(
                        target.getEmpresa().getId(),
                        target.getEmpresa().getNomeEmpresa(),
                        target.getEmpresa().getDescricao(),
                        target.getEmpresa().getWebsiteUrl(),
                        target.getEmpresa().getSetor())
                : null;

        List<NoticiaResponseDTO> pubs = noticiaRepository.findByUser_IdOrderByDataPublicacaoDesc(target.getId())
                .stream()
                .map(n -> NoticiaResponseDTO.from(
                        n,
                        curtidaNoticiaRepository.countByNoticia_Id(n.getId()),
                        comentarioRepository.countByNoticia_Id(n.getId()),
                        curtidaNoticiaRepository.existsByUser_IdAndNoticia_Id(viewerId, n.getId())))
                .toList();

        List<ComunidadeResponseDTO> coms = comunidadeMembroRepository.findByUser_IdOrderByDataEntradaDesc(target.getId())
                .stream()
                .map(m -> ComunidadeResponseDTO.from(
                        m.getComunidade(),
                        comunidadeMembroRepository.countByComunidade_Id(m.getComunidade().getId()),
                        comunidadeMembroRepository.existsByComunidade_IdAndUser_Id(m.getComunidade().getId(), viewerId)))
                .toList();

        List<ProjetoResponseDTO> projetos = target.getDev() != null
                ? projetoRepository.findByDev_IdOrderByDataCriacaoDesc(target.getDev().getId())
                        .stream().map(ProjetoResponseDTO::from).toList()
                : List.of();

        return new PerfilPublicoDTO(
                target.getId(),
                target.getNome(),
                target.getUsername(),
                target.getBiografia(),
                available,
                devDTO,
                empresaDTO,
                pubs,
                coms,
                projetos
        );
    }
}
