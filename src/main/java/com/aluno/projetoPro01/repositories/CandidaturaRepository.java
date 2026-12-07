package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.Candidatura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CandidaturaRepository extends JpaRepository<Candidatura, Long> {
    Optional<Candidatura> findByOferta_IdAndDev_Id(Long ofertaId, Long devId);
    boolean existsByOferta_IdAndDev_Id(Long ofertaId, Long devId);
    List<Candidatura> findByOferta_IdOrderByDataCandidaturaDesc(Long ofertaId);
    List<Candidatura> findByDev_IdOrderByDataCandidaturaDesc(Long devId);
    long countByOferta_Id(Long ofertaId);
    @Modifying
    void deleteByDev_Id(Long devId);
}
