package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.CandidaturaRequestDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.CandidaturaResponseDTO;
import com.aluno.projetoPro01.dto.OfertaEmpregoResponseDTO.OfertaEmpregoCreateDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Candidatura;
import com.aluno.projetoPro01.models.Dev;
import com.aluno.projetoPro01.models.Empresa;
import com.aluno.projetoPro01.models.OfertaEmprego;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.models.enums.StatusCandidaturaEnum;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.repositories.CandidaturaRepository;
import com.aluno.projetoPro01.repositories.DevRepository;
import com.aluno.projetoPro01.repositories.EmpresaRepository;
import com.aluno.projetoPro01.repositories.OfertaEmpregoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OfertaEmpregoService {

    @Autowired
    private OfertaEmpregoRepository ofertaRepository;

    @Autowired
    private CandidaturaRepository candidaturaRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private DevRepository devRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificacaoService notificacaoService;

    @Transactional(readOnly = true)
    public List<OfertaEmpregoResponseDTO> listarFiltradas(String nivel, String modalidade, String tipoContrato, String termo) {
        String n = (nivel != null && !nivel.isBlank()) ? nivel.trim() : null;
        String m = (modalidade != null && !modalidade.isBlank()) ? modalidade.trim() : null;
        String tc = (tipoContrato != null && !tipoContrato.isBlank()) ? tipoContrato.trim() : null;
        String q = (termo != null && !termo.isBlank()) ? termo.trim() : null;

        Long devId = resolveCurrentDevIdOrNull();
        return ofertaRepository.searchFiltered(n, m, tc, q).stream()
                .map(o -> toDto(o, devId))
                .toList();
    }

    @Transactional(readOnly = true)
    public OfertaEmpregoResponseDTO buscarPorIdDto(Long id) {
        OfertaEmprego o = findById(id);
        return toDto(o, resolveCurrentDevIdOrNull());
    }

    @Transactional(readOnly = true)
    public List<OfertaEmpregoResponseDTO> listarPorEmpresa(Long empresaId) {
        Long devId = resolveCurrentDevIdOrNull();
        return ofertaRepository.findByEmpresa_IdOrderByDataPublicacaoDesc(empresaId).stream()
                .map(o -> toDto(o, devId))
                .toList();
    }

    public OfertaEmprego findById(Long id) {
        return ofertaRepository.findById(id).orElseThrow(() ->
                new EntityNotFoundException("Oferta de emprego não encontrada com ID: " + id));
    }

    @Transactional
    public OfertaEmpregoResponseDTO criar(OfertaEmpregoCreateDTO dto) {
        var auth = userService.authenticated();
        if (!auth.hasRole(ProfileEnum.EMPRESA) && !auth.hasRole(ProfileEnum.ADMIN)) {
            throw new AuthorizationException("Apenas perfis Empresa ativos podem publicar ofertas de emprego.");
        }
        Empresa empresa = empresaRepository.findByUser_Id(auth.getId()).orElseThrow(() ->
                new AuthorizationException("Você precisa possuir um perfil Empresa cadastrado para publicar vagas."));

        OfertaEmprego oferta = new OfertaEmprego();
        oferta.setEmpresa(empresa);
        oferta.setTitulo(dto.titulo().trim());
        oferta.setDescricao(dto.descricao().trim());
        oferta.setRequisitos(dto.requisitos() != null ? dto.requisitos().trim() : null);
        oferta.setTipoContrato(dto.tipoContrato().trim());
        oferta.setModalidade(dto.modalidade().trim());
        oferta.setNivel(dto.nivel().trim());
        oferta.setSalario(dto.salario() != null ? dto.salario().trim() : null);
        oferta.setAtiva(true);
        oferta.setDataPublicacao(LocalDateTime.now());
        OfertaEmprego saved = ofertaRepository.save(oferta);

        notificacaoService.criar(
                empresa.getUser(),
                "Vaga publicada",
                "A vaga \"" + saved.getTitulo() + "\" foi publicada no mural de oportunidades.",
                TipoNotificacaoEnum.SUCESSO,
                "CANDIDATURA",
                "ofertas.html"
        );
        return toDto(saved, null);
    }

    @Transactional
    public OfertaEmpregoResponseDTO atualizar(Long id, OfertaEmpregoCreateDTO dto) {
        OfertaEmprego existing = findById(id);
        validateEmpresaOwnerOrAdmin(existing);

        if (dto.titulo() != null && !dto.titulo().isBlank()) existing.setTitulo(dto.titulo().trim());
        if (dto.descricao() != null && !dto.descricao().isBlank()) existing.setDescricao(dto.descricao().trim());
        if (dto.requisitos() != null) existing.setRequisitos(dto.requisitos().trim());
        if (dto.tipoContrato() != null && !dto.tipoContrato().isBlank()) existing.setTipoContrato(dto.tipoContrato().trim());
        if (dto.modalidade() != null && !dto.modalidade().isBlank()) existing.setModalidade(dto.modalidade().trim());
        if (dto.nivel() != null && !dto.nivel().isBlank()) existing.setNivel(dto.nivel().trim());
        if (dto.salario() != null) existing.setSalario(dto.salario().trim());

        return toDto(ofertaRepository.save(existing), null);
    }

    @Transactional
    public void excluir(Long id) {
        OfertaEmprego existing = findById(id);
        validateEmpresaOwnerOrAdmin(existing);
        ofertaRepository.delete(existing);
    }

    @Transactional
    public CandidaturaResponseDTO candidatar(Long ofertaId, CandidaturaRequestDTO req) {
        var auth = userService.authenticated();
        if (!auth.hasRole(ProfileEnum.DEV)) {
            throw new AuthorizationException("Apenas usuários com perfil Dev ativo podem se candidatar às vagas.");
        }
        Dev dev = devRepository.findByUser_Id(auth.getId()).orElseThrow(() ->
                new AuthorizationException("Você precisa possuir um perfil Dev cadastrado para se candidatar."));

        OfertaEmprego oferta = findById(ofertaId);
        if (!Boolean.TRUE.equals(oferta.getAtiva())) {
            throw new IllegalStateException("Esta oferta de emprego não está mais ativa.");
        }
        if (candidaturaRepository.existsByOferta_IdAndDev_Id(ofertaId, dev.getId())) {
            throw new IllegalStateException("Você já se candidatou a esta vaga.");
        }

        Candidatura cand = new Candidatura();
        cand.setOferta(oferta);
        cand.setDev(dev);
        cand.setMensagem(req != null && req.mensagem() != null ? req.mensagem().trim() : null);
        cand.setStatus(StatusCandidaturaEnum.ENVIADA);
        cand.setDataCandidatura(LocalDateTime.now());
        Candidatura saved = candidaturaRepository.save(cand);

        notificacaoService.criar(
                dev.getUser(),
                "Candidatura enviada",
                "Sua candidatura para \"" + oferta.getTitulo() + "\" (" + oferta.getEmpresa().getNomeEmpresa() + ") foi registrada.",
                TipoNotificacaoEnum.SUCESSO,
                "CANDIDATURA",
                "ofertas.html"
        );
        notificacaoService.criar(
                oferta.getEmpresa().getUser(),
                "Nova candidatura recebida",
                dev.getUser().getNome() + " (@" + dev.getUser().getUsername() + ") candidatou-se à vaga \"" + oferta.getTitulo() + "\".",
                TipoNotificacaoEnum.INFORMATIVO,
                "CANDIDATURA",
                "ofertas.html"
        );

        return CandidaturaResponseDTO.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CandidaturaResponseDTO> listarCandidaturasDaOferta(Long ofertaId) {
        OfertaEmprego oferta = findById(ofertaId);
        validateEmpresaOwnerOrAdmin(oferta);
        return candidaturaRepository.findByOferta_IdOrderByDataCandidaturaDesc(ofertaId)
                .stream()
                .map(CandidaturaResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CandidaturaResponseDTO> minhasCandidaturas() {
        var auth = userService.authenticated();
        Dev dev = devRepository.findByUser_Id(auth.getId()).orElseThrow(() ->
                new AuthorizationException("Perfil Dev não cadastrado nesta conta."));
        return candidaturaRepository.findByDev_IdOrderByDataCandidaturaDesc(dev.getId())
                .stream()
                .map(CandidaturaResponseDTO::from)
                .toList();
    }

    @Transactional
    public CandidaturaResponseDTO atualizarStatusCandidatura(Long candidaturaId, String novoStatusStr) {
        Candidatura cand = candidaturaRepository.findById(candidaturaId).orElseThrow(() ->
                new EntityNotFoundException("Candidatura não encontrada com ID: " + candidaturaId));
        validateEmpresaOwnerOrAdmin(cand.getOferta());

        StatusCandidaturaEnum novoStatus = StatusCandidaturaEnum.valueOf(novoStatusStr.trim().toUpperCase());
        cand.setStatus(novoStatus);
        Candidatura saved = candidaturaRepository.save(cand);

        TipoNotificacaoEnum notifTipo = switch (novoStatus) {
            case ACEITA -> TipoNotificacaoEnum.SUCESSO;
            case RECUSADA -> TipoNotificacaoEnum.ERRO;
            case EM_ANALISE, ENVIADA -> TipoNotificacaoEnum.AVISO;
        };
        notificacaoService.criar(
                cand.getDev().getUser(),
                "Atualização na candidatura: " + cand.getOferta().getTitulo(),
                "O status da sua candidatura para \"" + cand.getOferta().getTitulo() + "\" foi atualizado para: " + novoStatus.name() + ".",
                notifTipo,
                "CANDIDATURA",
                "ofertas.html"
        );

        return CandidaturaResponseDTO.from(saved);
    }

    private void validateEmpresaOwnerOrAdmin(OfertaEmprego oferta) {
        var auth = userService.authenticated();
        if (auth.hasRole(ProfileEnum.ADMIN)) {
            return;
        }
        if (!auth.hasRole(ProfileEnum.EMPRESA)
                || oferta.getEmpresa() == null
                || oferta.getEmpresa().getUser() == null
                || !oferta.getEmpresa().getUser().getId().equals(auth.getId())) {
            throw new AuthorizationException("Apenas a empresa anunciante ou um administrador pode gerenciar esta vaga.");
        }
    }

    private Long resolveCurrentDevIdOrNull() {
        try {
            Long userId = userService.authenticated().getId();
            return devRepository.findByUser_Id(userId).map(Dev::getId).orElse(null);
        } catch (AuthorizationException ex) {
            return null;
        }
    }

    private OfertaEmpregoResponseDTO toDto(OfertaEmprego o, Long devId) {
        long total = candidaturaRepository.countByOferta_Id(o.getId());
        boolean jaCandidatado = false;
        String status = null;
        if (devId != null) {
            var opt = candidaturaRepository.findByOferta_IdAndDev_Id(o.getId(), devId);
            if (opt.isPresent()) {
                jaCandidatado = true;
                status = opt.get().getStatus().name();
            }
        }
        return OfertaEmpregoResponseDTO.from(o, total, jaCandidatado, status);
    }
}
