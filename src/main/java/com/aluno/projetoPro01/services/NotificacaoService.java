package com.aluno.projetoPro01.services;

import com.aluno.projetoPro01.dto.NotificacaoResponseDTO;
import com.aluno.projetoPro01.exceptions.AuthorizationException;
import com.aluno.projetoPro01.models.Notificacao;
import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.enums.TipoNotificacaoEnum;
import com.aluno.projetoPro01.repositories.NotificacaoRepository;
import com.aluno.projetoPro01.repositories.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificacaoService {

    @Autowired
    private NotificacaoRepository notificacaoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Transactional
    public Notificacao criar(User destinatario, String titulo, String mensagem, TipoNotificacaoEnum tipo, String categoriaEvento, String linkReferencia) {
        if (destinatario == null || destinatario.getId() == null) {
            return null;
        }
        User managedUser = userRepository.findById(destinatario.getId()).orElse(null);
        if (managedUser == null) {
            return null;
        }
        Notificacao n = new Notificacao();
        n.setUser(managedUser);
        n.setTitulo(titulo);
        n.setMensagem(mensagem);
        n.setTipo(tipo != null ? tipo : TipoNotificacaoEnum.INFORMATIVO);
        n.setCategoriaEvento(categoriaEvento != null ? categoriaEvento : "SISTEMA");
        n.setLida(false);
        n.setLinkReferencia(linkReferencia);
        n.setDataCriacao(LocalDateTime.now());
        return notificacaoRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificacaoResponseDTO> listarDoUsuarioAtual() {
        Long userId = userService.authenticated().getId();
        return notificacaoRepository.findByUser_IdOrderByDataCriacaoDesc(userId)
                .stream()
                .map(NotificacaoResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long contarNaoLidasDoUsuarioAtual() {
        Long userId = userService.authenticated().getId();
        return notificacaoRepository.countByUser_IdAndLidaFalse(userId);
    }

    @Transactional
    public NotificacaoResponseDTO marcarComoLida(Long notificacaoId) {
        Long userId = userService.authenticated().getId();
        Notificacao n = notificacaoRepository.findById(notificacaoId)
                .orElseThrow(() -> new EntityNotFoundException("Notificação não encontrada com ID: " + notificacaoId));
        if (!n.getUser().getId().equals(userId) && !userService.isAdmin()) {
            throw new AuthorizationException("Acesso negado!");
        }
        n.setLida(true);
        return NotificacaoResponseDTO.from(notificacaoRepository.save(n));
    }

    @Transactional
    public int marcarTodasComoLidas() {
        Long userId = userService.authenticated().getId();
        return notificacaoRepository.markAllAsRead(userId);
    }
}
