package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Empresa;
import com.aluno.projetoPro01.models.Game;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.repositories.EmpresaRepository;
import com.aluno.projetoPro01.repositories.GameRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EmpresaService {

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    public Empresa findById(Long id) {
        return this.empresaRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Empresa não encontrada com ID: " + id));
    }

    public Empresa findByUserIdOrThrow(Long userId) {
        return this.empresaRepository.findByUser_Id(userId).orElseThrow(() ->
                new AuthorizationException("Você precisa possuir um perfil Empresa cadastrado para realizar esta operação."));
    }

    public List<Empresa> findAll() {
        return this.empresaRepository.findAll();
    }

    @Transactional
    public Empresa create(Empresa obj) {
        var authUser = userService.authenticated();
        Long targetUserId = obj.getIdUsuario();
        final Long resolvedUserId = (targetUserId == null) ? authUser.getId() : targetUserId;
        if (!userService.isAdmin() && !resolvedUserId.equals(authUser.getId())) {
            throw new AuthorizationException("Você só pode criar um perfil Empresa para sua própria conta.");
        }

        User user = this.userRepository.findById(resolvedUserId).orElseThrow(() ->
                new EntityNotFoundException("Usuário não encontrado com ID: " + resolvedUserId));

        if (this.empresaRepository.findByUser_Id(user.getId()).isPresent()) {
            throw new IllegalStateException("Esta conta já possui um perfil Empresa cadastrado.");
        }
        if (obj.getNomeEmpresa() == null || obj.getNomeEmpresa().isBlank()) {
            throw new IllegalArgumentException("Nome da empresa é obrigatório.");
        }
        if (obj.getCnpj() == null || obj.getCnpj().isBlank()) {
            throw new IllegalArgumentException("CNPJ é obrigatório para cadastro de Empresa.");
        }
        String normalizedCnpj = validateAndNormalizeCnpj(obj.getCnpj());
        if (this.empresaRepository.findByCnpj(normalizedCnpj).isPresent()) {
            throw new IllegalStateException("Já existe uma empresa cadastrada com este CNPJ.");
        }
        if (obj.getSetor() == null || obj.getSetor().isBlank()) {
            throw new IllegalArgumentException("Setor de atuação da empresa é obrigatório.");
        }

        obj.setId(null);
        obj.setUser(user);
        obj.setNomeEmpresa(obj.getNomeEmpresa().trim());
        obj.setCnpj(normalizedCnpj);
        obj.setSetor(obj.getSetor().trim());
        Empresa saved = this.empresaRepository.save(obj);

        user.addProfile(ProfileEnum.EMPRESA);
        user.setEmpresa(saved);
        this.userRepository.save(user);

        notificacaoService.criar(
                user,
                "Perfil Empresa ativado",
                "O perfil empresarial \"" + saved.getNomeEmpresa() + "\" foi ativado! Agora você pode organizar Game Jams e publicar ofertas de emprego.",
                TipoNotificacaoEnum.SUCESSO,
                "SISTEMA",
                "perfil.html"
        );
        return saved;
    }

    @Transactional
    public Empresa update(Empresa obj) {
        if (obj.getId() == null) {
            throw new EntityNotFoundException("ID da empresa não fornecido para atualização.");
        }
        Empresa existing = findById(obj.getId());
        userService.validateOwnerOrAdmin(existing.getIdUsuario());

        if (obj.getNomeEmpresa() != null && !obj.getNomeEmpresa().isBlank()) {
            existing.setNomeEmpresa(obj.getNomeEmpresa().trim());
        }
        if (obj.getDescricao() != null) {
            existing.setDescricao(obj.getDescricao().trim());
        }
        if (obj.getCnpj() != null && !obj.getCnpj().isBlank()) {
            String newCnpj = validateAndNormalizeCnpj(obj.getCnpj());
            this.empresaRepository.findByCnpj(newCnpj)
                    .filter(e -> !e.getId().equals(existing.getId()))
                    .ifPresent(e -> {
                        throw new IllegalStateException("Já existe uma empresa cadastrada com este CNPJ.");
                    });
            existing.setCnpj(newCnpj);
        }
        if (obj.getWebsiteUrl() != null) {
            existing.setWebsiteUrl(obj.getWebsiteUrl().trim());
        }
        if (obj.getSetor() != null && !obj.getSetor().isBlank()) {
            existing.setSetor(obj.getSetor().trim());
        }
        return this.empresaRepository.save(existing);
    }

    public static String validateAndNormalizeCnpj(String rawCnpj) {
        if (rawCnpj == null || rawCnpj.isBlank()) {
            throw new IllegalArgumentException("CNPJ é obrigatório.");
        }
        String trimmed = rawCnpj.trim();
        String digits = trimmed.replaceAll("\\D", "");
        if (digits.length() != 14 || digits.chars().distinct().count() <= 1) {
            throw new IllegalArgumentException("CNPJ inválido: informe 14 dígitos válidos.");
        }
        return trimmed;
    }

    @Transactional
    public void delete(Long id) {
        Empresa empresa = findById(id);
        userService.validateOwnerOrAdmin(empresa.getIdUsuario());

        List<Game> games = gameRepository.findByEmpresaId(id);
        games.forEach(g -> g.setEmpresa(null));
        gameRepository.saveAll(games);

        User user = empresa.getUser();
        if (user != null) {
            user.getProfiles().remove(ProfileEnum.EMPRESA);
            user.setEmpresa(null);
            userRepository.save(user);
        }
        this.empresaRepository.delete(empresa);
    }

    public List<Game> findGamesByEmpresaId(Long empresaId) {
        findById(empresaId);
        return this.gameRepository.findByEmpresaId(empresaId);
    }
}
