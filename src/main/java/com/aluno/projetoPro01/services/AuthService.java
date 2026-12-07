package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.AuthSessionDTO;
import com.aluno.projetoPro01.dto.DevResponseDTO;
import com.aluno.projetoPro01.dto.EmpresaResponseDTO;
import com.aluno.projetoPro01.dto.RegisterRequestDTO;
import com.aluno.projetoPro01.dto.UserResponseDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Dev;
import com.aluno.projetoPro01.models.Empresa;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.repositories.DevRepository;
import com.aluno.projetoPro01.repositories.EmpresaRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import com.aluno.projetoPro01.security.JWTUtil;
import com.aluno.projetoPro01.security.UserSpringSecurity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DevRepository devRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    @Autowired
    private JWTUtil jwtUtil;

    @Transactional
    public AuthSessionDTO register(RegisterRequestDTO req) {
        ProfileEnum requestedType = req.tipoPerfil() == null || req.tipoPerfil().isBlank()
                ? ProfileEnum.USER
                : ProfileEnum.fromNameOrRole(req.tipoPerfil());

        if (requestedType == ProfileEnum.ADMIN) {
            throw new AuthorizationException("Não é permitido cadastrar conta ADMIN pelo registro público.");
        }

        String normalizedUsername = req.username().trim();
        String normalizedEmail = req.email().trim().toLowerCase();

        if (userRepository.findByUsername(normalizedUsername).isPresent()) {
            throw new IllegalStateException("Já existe uma conta cadastrada com este username.");
        }
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalStateException("Já existe uma conta cadastrada com este e-mail.");
        }

        if (requestedType == ProfileEnum.DEV) {
            if (req.especialidade() == null || req.especialidade().isBlank()) {
                throw new IllegalArgumentException("Especialidade é obrigatória para perfil Dev.");
            }
            if (req.dataNascimento() == null) {
                throw new IllegalArgumentException("Data de nascimento é obrigatória para perfil Dev.");
            }
            if (!req.dataNascimento().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("A data de nascimento deve ser anterior à data atual.");
            }
            if (req.status() != null && !req.status().isBlank()) {
                DevService.normalizeAndValidateDevStatus(req.status());
            }
        }

        if (requestedType == ProfileEnum.EMPRESA) {
            if (req.nomeEmpresa() == null || req.nomeEmpresa().isBlank()) {
                throw new IllegalArgumentException("Nome da empresa é obrigatório para perfil Empresa.");
            }
            String normalizedCnpj = EmpresaService.validateAndNormalizeCnpj(req.cnpj());
            if (empresaRepository.findByCnpj(normalizedCnpj).isPresent()) {
                throw new IllegalStateException("Já existe uma empresa cadastrada com este CNPJ.");
            }
            if (req.setor() == null || req.setor().isBlank()) {
                throw new IllegalArgumentException("Setor é obrigatório para perfil Empresa.");
            }
        }

        User user = new User();
        user.setNome(req.nome().trim());
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setBiografia(req.biografia() != null ? req.biografia().trim() : null);

        Set<ProfileEnum> profiles = new HashSet<>();
        profiles.add(ProfileEnum.USER);
        if (requestedType == ProfileEnum.DEV || requestedType == ProfileEnum.EMPRESA) {
            profiles.add(requestedType);
        }
        user.setProfiles(profiles);
        User savedUser = userRepository.save(user);

        Dev savedDev = null;
        if (requestedType == ProfileEnum.DEV) {
            Dev dev = new Dev();
            dev.setUser(savedUser);
            dev.setEspecialidade(req.especialidade().trim());
            dev.setDataNascimento(req.dataNascimento());
            dev.setStatus(req.status() != null && !req.status().isBlank()
                    ? DevService.normalizeAndValidateDevStatus(req.status())
                    : "DISPONIVEL");
            dev.setGithubUrl(req.githubUrl() != null ? req.githubUrl().trim() : null);
            dev.setBiografia(req.biografiaDev() != null && !req.biografiaDev().isBlank() ? req.biografiaDev().trim() : savedUser.getBiografia());
            savedDev = devRepository.save(dev);
            savedUser.setDev(savedDev);
        }

        Empresa savedEmpresa = null;
        if (requestedType == ProfileEnum.EMPRESA) {
            Empresa empresa = new Empresa();
            empresa.setUser(savedUser);
            empresa.setNomeEmpresa(req.nomeEmpresa().trim());
            empresa.setCnpj(EmpresaService.validateAndNormalizeCnpj(req.cnpj()));
            empresa.setSetor(req.setor().trim());
            empresa.setWebsiteUrl(req.websiteUrl() != null ? req.websiteUrl().trim() : null);
            empresa.setDescricao(req.descricaoEmpresa() != null && !req.descricaoEmpresa().isBlank() ? req.descricaoEmpresa().trim() : savedUser.getBiografia());
            savedEmpresa = empresaRepository.save(empresa);
            savedUser.setEmpresa(savedEmpresa);
        }

        notificacaoService.criar(
                savedUser,
                "Bem-vindo ao OdysPlay!",
                "Sua conta (" + requestedType.name() + ") foi criada com sucesso.",
                TipoNotificacaoEnum.SUCESSO,
                "SISTEMA",
                "home.html"
        );

        UserSpringSecurity securityUser = new UserSpringSecurity(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getPassword(),
                profiles,
                requestedType
        );
        String token = jwtUtil.generateToken(securityUser, requestedType);

        List<String> available = profiles.stream().map(Enum::name).sorted().toList();
        return new AuthSessionDTO(
                token,
                "Bearer",
                requestedType.name(),
                available,
                UserResponseDTO.from(savedUser),
                DevResponseDTO.from(savedDev),
                EmpresaResponseDTO.from(savedEmpresa)
        );
    }

    @Transactional(readOnly = true)
    public AuthSessionDTO getCurrentSession() {
        UserSpringSecurity auth = userService.authenticated();
        User user = userService.authenticatedUserEntity();
        Set<ProfileEnum> availableSet = userService.resolveAvailableProfiles(user);
        List<String> available = availableSet.stream().map(Enum::name).sorted().toList();

        String active = auth.getActiveProfile() != null
                ? auth.getActiveProfile().name()
                : (availableSet.contains(ProfileEnum.ADMIN) ? ProfileEnum.ADMIN.name() : ProfileEnum.USER.name());

        return new AuthSessionDTO(
                null,
                "Bearer",
                active,
                available,
                UserResponseDTO.from(user),
                DevResponseDTO.from(user.getDev()),
                EmpresaResponseDTO.from(user.getEmpresa())
        );
    }

    @Transactional(readOnly = true)
    public AuthSessionDTO switchProfile(String targetProfileStr) {
        User user = userService.authenticatedUserEntity();
        ProfileEnum target = ProfileEnum.fromNameOrRole(targetProfileStr);
        Set<ProfileEnum> availableSet = userService.resolveAvailableProfiles(user);

        if (!availableSet.contains(target)) {
            throw new AuthorizationException(
                    "Você não possui o perfil " + target.name() + " cadastrado nesta conta.");
        }
        if (target == ProfileEnum.DEV && user.getDev() == null) {
            throw new AuthorizationException("Nenhum perfil Dev vinculado a esta conta.");
        }
        if (target == ProfileEnum.EMPRESA && user.getEmpresa() == null) {
            throw new AuthorizationException("Nenhum perfil Empresa vinculado a esta conta.");
        }

        UserSpringSecurity scoped = new UserSpringSecurity(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPassword(),
                availableSet,
                target
        );
        String newToken = jwtUtil.generateToken(scoped, target);
        List<String> available = availableSet.stream().map(Enum::name).sorted().toList();

        return new AuthSessionDTO(
                newToken,
                "Bearer",
                target.name(),
                available,
                UserResponseDTO.from(user),
                DevResponseDTO.from(user.getDev()),
                EmpresaResponseDTO.from(user.getEmpresa())
        );
    }
}
