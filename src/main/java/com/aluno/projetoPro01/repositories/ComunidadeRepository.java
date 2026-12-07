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
    List<Comunidade> findAllByOrderByDataCriacaoDesc();

    @Query("""
            select c from Comunidade c
            where (:topico is null or lower(c.topicoPrincipal) like lower(concat('%', :topico, '%')))
              and (:termo is null or lower(c.nome) like lower(concat('%', :termo, '%'))
                   or lower(c.descricao) like lower(concat('%', :termo, '%'))
                   or lower(c.topicoPrincipal) like lower(concat('%', :termo, '%')))
            order by c.dataCriacao desc, c.id desc
            """)
    List<Comunidade> searchFiltered(@Param("topico") String topico, @Param("termo") String termo);

    @Query("select c.id as id, c.nome as nome, c.descricao as descricao, c.topicoPrincipal as topicoPrincipal, c.dataCriacao as dataCriacao from Comunidade c order by c.dataCriacao desc")
    List<ComunidadeSummary> findAllSummary();

    @Query("select c.id as id, c.nome as nome, c.descricao as descricao, c.topicoPrincipal as topicoPrincipal, c.dataCriacao as dataCriacao from Comunidade c where c.user.id = :userId order by c.dataCriacao desc")
    List<ComunidadeSummary> findSummaryByUserId(@Param("userId") Long userId);

    Optional<Comunidade> findByNome(String nome);
}
