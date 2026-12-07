package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.ComunidadeMembro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ComunidadeMembroRepository extends JpaRepository<ComunidadeMembro, Long> {
    Optional<ComunidadeMembro> findByComunidade_IdAndUser_Id(Long comunidadeId, Long userId);
    boolean existsByComunidade_IdAndUser_Id(Long comunidadeId, Long userId);
    long countByComunidade_Id(Long comunidadeId);
    List<ComunidadeMembro> findByComunidade_IdOrderByDataEntradaAsc(Long comunidadeId);
    List<ComunidadeMembro> findByUser_IdOrderByDataEntradaDesc(Long userId);
    @Modifying
    void deleteByComunidade_Id(Long comunidadeId);
    @Modifying
    void deleteByUser_Id(Long userId);
}
