package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.Comunidade;
import com.aluno.projetoPro01.projection.ComunidadeSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ComunidadeRepository extends JpaRepository<Comunidade, Long> {
    List<Comunidade> findByUserId(Long userId);
    List<Comunidade> findByUser_Id(Long userId);
    @Query("select c.id as id, c.nome as nome, c.descricao as descricao, c.topicoPrincipal as topicoPrincipal, c.dataCriacao as dataCriacao from Comunidade c")
    List<ComunidadeSummary> findAllSummary();
    @Query("select c.id as id, c.nome as nome, c.descricao as descricao, c.topicoPrincipal as topicoPrincipal, c.dataCriacao as dataCriacao from Comunidade c where c.user.id = :userId")
    List<ComunidadeSummary> findSummaryByUserId(@Param("userId") Long userId);
    Optional<Comunidade> findByNome(String nome);
}
