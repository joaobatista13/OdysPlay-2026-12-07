package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.Projeto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjetoRepository extends JpaRepository<Projeto, Long> {
    List<Projeto> findByDev_IdOrderByDataCriacaoDesc(Long devId);
    List<Projeto> findAllByOrderByDataCriacaoDesc();
}
