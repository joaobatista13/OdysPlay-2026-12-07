package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.CurtidaNoticia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CurtidaNoticiaRepository extends JpaRepository<CurtidaNoticia, Long> {
    Optional<CurtidaNoticia> findByUser_IdAndNoticia_Id(Long userId, Long noticiaId);
    boolean existsByUser_IdAndNoticia_Id(Long userId, Long noticiaId);
    long countByNoticia_Id(Long noticiaId);
    List<CurtidaNoticia> findByUser_IdOrderByDataCurtidaDesc(Long userId);
    @Modifying
    void deleteByNoticia_Id(Long noticiaId);
    @Modifying
    void deleteByUser_Id(Long userId);
}
