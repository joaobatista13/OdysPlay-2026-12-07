package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.GameJamInscricao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GameJamInscricaoRepository extends JpaRepository<GameJamInscricao, Long> {
    Optional<GameJamInscricao> findByGame_IdAndDev_Id(Long gameId, Long devId);
    boolean existsByGame_IdAndDev_Id(Long gameId, Long devId);
    long countByGame_Id(Long gameId);
    List<GameJamInscricao> findByGame_IdOrderByDataInscricaoAsc(Long gameId);
    List<GameJamInscricao> findByDev_IdOrderByDataInscricaoDesc(Long devId);
    @Modifying
    void deleteByGame_Id(Long gameId);
    @Modifying
    void deleteByDev_Id(Long devId);
}
