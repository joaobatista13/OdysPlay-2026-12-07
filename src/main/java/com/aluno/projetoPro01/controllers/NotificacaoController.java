package com.aluno.projetoPro01.controllers;

import com.aluno.projetoPro01.dto.NotificacaoResponseDTO;
import com.aluno.projetoPro01.services.NotificacaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/notificacao", "/notificacoes"})
public class NotificacaoController {

    private final NotificacaoService service;

    public NotificacaoController(NotificacaoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listar() {
        List<NotificacaoResponseDTO> items = service.listarDoUsuarioAtual();
        long naoLidas = service.contarNaoLidasDoUsuarioAtual();
        return ResponseEntity.ok(Map.of(
                "naoLidasCount", naoLidas,
                "notificacoes", items
        ));
    }

    @PatchMapping("/{id}/lida")
    public ResponseEntity<NotificacaoResponseDTO> marcarComoLida(@PathVariable Long id) {
        return ResponseEntity.ok(service.marcarComoLida(id));
    }

    @PatchMapping("/ler-todas")
    public ResponseEntity<Map<String, Integer>> marcarTodasComoLidas() {
        int atualizadas = service.marcarTodasComoLidas();
        return ResponseEntity.ok(Map.of("atualizadas", atualizadas));
    }
}
