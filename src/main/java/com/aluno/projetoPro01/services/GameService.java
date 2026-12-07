package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.GameResponseDTO;
import com.aluno.projetoPro01.dto.GameResponseDTO.GameJamInscricaoRequestDTO;
import com.aluno.projetoPro01.dto.GameResponseDTO.GameJamInscricaoResponseDTO;
import com.aluno.projetoPro01.dto.OrganizadoresDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Dev;
import com.aluno.projetoPro01.models.Empresa;
import com.aluno.projetoPro01.models.Game;
import com.aluno.projetoPro01.models.GameJamInscricao;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.repositories.DevRepository;
import com.aluno.projetoPro01.repositories.EmpresaRepository;
import com.aluno.projetoPro01.repositories.GameJamInscricaoRepository;
import com.aluno.projetoPro01.repositories.GameRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class GameService {

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private DevRepository devRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private GameJamInscricaoRepository inscricaoRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    public Game findById(Long id) {
        return this.gameRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Game Jam não encontrada com ID: " + id));
    }

    @Transactional(readOnly = true)
    public GameResponseDTO findByIdDto(Long id) {
        return toDto(findById(id));
    }

    @Transactional(readOnly = true)
    public List<Game> findAll() {
        return this.gameRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<GameResponseDTO> findAllDtos() {
        return this.gameRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public Game create(Game obj) {
        var auth = userService.authenticated();
        if (!auth.hasRole(ProfileEnum.ADMIN) && !auth.hasRole(ProfileEnum.EMPRESA)) {
            throw new AuthorizationException("Apenas perfis Empresa ou Admin podem criar Game Jams.");
        }

        if (obj.getNomeGameJam() == null || obj.getNomeGameJam().isBlank()
                || obj.getTema() == null || obj.getTema().isBlank()
                || obj.getRegras() == null || obj.getRegras().isBlank()
                || obj.getDescricaoGameJam() == null || obj.getDescricaoGameJam().isBlank()) {
            throw new IllegalArgumentException("Nome, tema, regras e descrição da Game Jam são obrigatórios.");
        }
        validateGameDatesAndLimits(obj.getDataLimiteInscricao(), obj.getDataResultado(), obj.getMaxParticipantes());

        obj.setId(null);
        obj.setNomeGameJam(obj.getNomeGameJam().trim());
        obj.setTema(obj.getTema().trim());
        obj.setRegras(obj.getRegras().trim());
        obj.setDescricaoGameJam(obj.getDescricaoGameJam().trim());
        if (!auth.hasRole(ProfileEnum.ADMIN)) {
            Empresa empresa = empresaRepository.findByUser_Id(auth.getId()).orElseThrow(() ->
                    new AuthorizationException("Você precisa ter um perfil Empresa cadastrado para organizar uma Game Jam."));
            obj.setEmpresa(empresa);
            obj.setDev(null);
        } else {
            if (obj.getIdDev() != null) {
                Dev dev = this.devRepository.findById(obj.getIdDev()).orElseThrow(() ->
                        new EntityNotFoundException("Desenvolvedor não encontrado com ID: " + obj.getIdDev()));
                obj.setDev(dev);
            }
            if (obj.getIdEmpresa() != null) {
                Empresa empresa = this.empresaRepository.findById(obj.getIdEmpresa()).orElseThrow(() ->
                        new EntityNotFoundException("Empresa não encontrada com ID: " + obj.getIdEmpresa()));
                obj.setEmpresa(empresa);
            }
        }
        if (obj.getTipo() == null || obj.getTipo().isBlank()) {
            obj.setTipo("PUBLICA");
        }
        Game saved = this.gameRepository.save(obj);

        if (saved.getEmpresa() != null && saved.getEmpresa().getUser() != null) {
            notificacaoService.criar(
                    saved.getEmpresa().getUser(),
                    "Game Jam publicada",
                    "Sua Game Jam \"" + saved.getNomeGameJam() + "\" está aberta na plataforma.",
                    TipoNotificacaoEnum.SUCESSO,
                    "GAME_JAM",
                    "gamejam.html?id=" + saved.getId()
            );
        }
        return saved;
    }

    @Transactional
    public Game update(Game obj) {
        if (obj.getId() == null) {
            throw new EntityNotFoundException("ID do game não fornecido para atualização.");
        }
        Game existing = findById(obj.getId());
        validateOwnerEmpresaOrAdmin(existing);

        if (obj.getNomeGameJam() != null && !obj.getNomeGameJam().isBlank()) {
            existing.setNomeGameJam(obj.getNomeGameJam().trim());
        }
        if (obj.getTema() != null && !obj.getTema().isBlank()) {
            existing.setTema(obj.getTema().trim());
        }
        if (obj.getRegras() != null && !obj.getRegras().isBlank()) {
            existing.setRegras(obj.getRegras().trim());
        }
        if (obj.getDescricaoGameJam() != null && !obj.getDescricaoGameJam().isBlank()) {
            existing.setDescricaoGameJam(obj.getDescricaoGameJam().trim());
        }
        if (obj.getPremios() != null) {
            existing.setPremios(obj.getPremios().trim());
        }
        if (obj.getDataLimiteInscricao() != null) {
            existing.setDataLimiteInscricao(obj.getDataLimiteInscricao());
        }
        if (obj.getDataResultado() != null) {
            existing.setDataResultado(obj.getDataResultado());
        }
        if (obj.getMaxParticipantes() != null) {
            existing.setMaxParticipantes(obj.getMaxParticipantes());
        }
        validateGameDatesAndLimits(existing.getDataLimiteInscricao(), existing.getDataResultado(), existing.getMaxParticipantes());
        if (obj.getTipo() != null && !obj.getTipo().isBlank()) {
            existing.setTipo(obj.getTipo().trim().toUpperCase());
        }
        if (userService.isAdmin()) {
            if (obj.getIdDev() != null) {
                Dev dev = this.devRepository.findById(obj.getIdDev()).orElseThrow(() ->
                        new EntityNotFoundException("Desenvolvedor não encontrado com ID: " + obj.getIdDev()));
                existing.setDev(dev);
            }
            if (obj.getIdEmpresa() != null) {
                Empresa empresa = this.empresaRepository.findById(obj.getIdEmpresa()).orElseThrow(() ->
                        new EntityNotFoundException("Empresa não encontrada com ID: " + obj.getIdEmpresa()));
                existing.setEmpresa(empresa);
            }
        }
        return this.gameRepository.save(existing);
    }

    private void validateGameDatesAndLimits(LocalDate limiteInscricao, LocalDate dataResultado, Integer maxParticipantes) {
        if (maxParticipantes != null && maxParticipantes <= 0) {
            throw new IllegalArgumentException("O limite máximo de participantes deve ser maior que zero.");
        }
        if (limiteInscricao != null && dataResultado != null && dataResultado.isBefore(limiteInscricao)) {
            throw new IllegalArgumentException("A data de anúncio dos vencedores não pode ser anterior ao prazo de inscrição.");
        }
    }

    @Transactional
    public void delete(Long id) {
        Game game = findById(id);
        validateOwnerEmpresaOrAdmin(game);
        inscricaoRepository.deleteByGame_Id(id);
        this.gameRepository.delete(game);
    }

    public OrganizadoresDTO findOrganizadores(Long gameId) {
        Game game = findById(gameId);
        return new OrganizadoresDTO(game.getDev(), game.getEmpresa());
    }

    @Transactional
    public GameJamInscricaoResponseDTO inscreverDev(Long gameId, GameJamInscricaoRequestDTO request) {
        var auth = userService.authenticated();
        if (!auth.hasRole(ProfileEnum.DEV)) {
            throw new AuthorizationException("Apenas usuários com perfil Dev ativo podem se inscrever em Game Jams.");
        }
        Dev dev = devRepository.findByUser_Id(auth.getId()).orElseThrow(() ->
                new AuthorizationException("Você precisa possuir um perfil Dev cadastrado para se inscrever."));

        Game game = findById(gameId);

        if (inscricaoRepository.existsByGame_IdAndDev_Id(gameId, dev.getId())) {
            throw new IllegalStateException("Este desenvolvedor já está inscrito nesta Game Jam.");
        }
        if (game.getDataLimiteInscricao() != null && LocalDate.now().isAfter(game.getDataLimiteInscricao())) {
            throw new IllegalStateException("O prazo de inscrição para esta Game Jam já foi encerrado.");
        }
        if (game.getMaxParticipantes() != null && game.getMaxParticipantes() > 0) {
            long total = inscricaoRepository.countByGame_Id(gameId);
            if (total >= game.getMaxParticipantes()) {
                throw new IllegalStateException("Esta Game Jam atingiu o limite máximo de participantes.");
            }
        }

        GameJamInscricao inscricao = new GameJamInscricao();
        inscricao.setGame(game);
        inscricao.setDev(dev);
        inscricao.setNomeProjeto(request != null && request.nomeProjeto() != null ? request.nomeProjeto().trim() : null);
        inscricao.setObservacao(request != null && request.observacao() != null ? request.observacao().trim() : null);
        inscricao.setStatus("INSCRITO");
        inscricao.setDataInscricao(LocalDateTime.now());
        GameJamInscricao saved = inscricaoRepository.save(inscricao);

        notificacaoService.criar(
                dev.getUser(),
                "Inscrição confirmada na Game Jam",
                "Você se inscreveu na Game Jam \"" + game.getNomeGameJam() + "\".",
                TipoNotificacaoEnum.SUCESSO,
                "GAME_JAM",
                "gamejam.html?id=" + game.getId()
        );

        if (game.getEmpresa() != null && game.getEmpresa().getUser() != null) {
            notificacaoService.criar(
                    game.getEmpresa().getUser(),
                    "Nova inscrição em Game Jam",
                    "O Dev " + dev.getUser().getNome() + " (@" + dev.getUser().getUsername() + ") inscreveu-se em \"" + game.getNomeGameJam() + "\".",
                    TipoNotificacaoEnum.INFORMATIVO,
                    "GAME_JAM",
                    "gamejam.html?id=" + game.getId()
            );
        }

        return GameJamInscricaoResponseDTO.from(saved);
    }

    @Transactional
    public void cancelarInscricao(Long gameId) {
        var auth = userService.authenticated();
        if (!auth.hasRole(ProfileEnum.DEV)) {
            throw new AuthorizationException("Apenas perfis Dev podem gerenciar inscrições em Game Jams.");
        }
        Dev dev = devRepository.findByUser_Id(auth.getId()).orElseThrow(() ->
                new AuthorizationException("Perfil Dev não encontrado para esta conta."));
        GameJamInscricao inscricao = inscricaoRepository.findByGame_IdAndDev_Id(gameId, dev.getId())
                .orElseThrow(() -> new EntityNotFoundException("Inscrição não encontrada nesta Game Jam."));
        inscricaoRepository.delete(inscricao);
    }

    @Transactional(readOnly = true)
    public List<GameJamInscricaoResponseDTO> listarInscricoes(Long gameId) {
        findById(gameId);
        return inscricaoRepository.findByGame_IdOrderByDataInscricaoAsc(gameId)
                .stream()
                .map(GameJamInscricaoResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GameJamInscricaoResponseDTO> minhasInscricoes() {
        Long userId = userService.authenticated().getId();
        Dev dev = devRepository.findByUser_Id(userId).orElseThrow(() ->
                new AuthorizationException("Perfil Dev não cadastrado nesta conta."));
        return inscricaoRepository.findByDev_IdOrderByDataInscricaoDesc(dev.getId())
                .stream()
                .map(GameJamInscricaoResponseDTO::from)
                .toList();
    }

    private void validateOwnerEmpresaOrAdmin(Game game) {
        var auth = userService.authenticated();
        if (auth.hasRole(ProfileEnum.ADMIN)) {
            return;
        }
        if (!auth.hasRole(ProfileEnum.EMPRESA)
                || game.getEmpresa() == null
                || game.getEmpresa().getUser() == null
                || !game.getEmpresa().getUser().getId().equals(auth.getId())) {
            throw new AuthorizationException("Apenas a empresa organizadora ou um administrador pode alterar esta Game Jam.");
        }
    }

    public GameResponseDTO toDto(Game game) {
        long count = inscricaoRepository.countByGame_Id(game.getId());
        boolean inscrito = false;
        try {
            Long userId = userService.authenticated().getId();
            var devOpt = devRepository.findByUser_Id(userId);
            if (devOpt.isPresent()) {
                inscrito = inscricaoRepository.existsByGame_IdAndDev_Id(game.getId(), devOpt.get().getId());
            }
        } catch (AuthorizationException ignored) {
        }
        return GameResponseDTO.from(game, count, inscrito);
    }
}
