package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComentarioRepository extends JpaRepository<Comentario, Long> {
    List<Comentario> findByNoticia_IdOrderByDataCriacaoAsc(Long noticiaId);
    long countByNoticia_Id(Long noticiaId);
    @Modifying
    void deleteByNoticia_Id(Long noticiaId);
    @Modifying
    void deleteByUser_Id(Long userId);
}
