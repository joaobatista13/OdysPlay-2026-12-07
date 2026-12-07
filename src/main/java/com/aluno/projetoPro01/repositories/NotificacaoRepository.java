package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findByUser_IdOrderByDataCriacaoDesc(Long userId);
    long countByUser_IdAndLidaFalse(Long userId);

    @Modifying
    @Query("update Notificacao n set n.lida = true where n.user.id = :userId and n.lida = false")
    int markAllAsRead(@Param("userId") Long userId);

    @Modifying
    void deleteByUser_Id(Long userId);
}
