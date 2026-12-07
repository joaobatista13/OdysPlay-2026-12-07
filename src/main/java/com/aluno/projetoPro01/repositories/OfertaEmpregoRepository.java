package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.OfertaEmprego;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfertaEmpregoRepository extends JpaRepository<OfertaEmprego, Long> {
    List<OfertaEmprego> findByEmpresa_IdOrderByDataPublicacaoDesc(Long empresaId);
    List<OfertaEmprego> findAllByOrderByDataPublicacaoDesc();

    @Query("""
            select o from OfertaEmprego o
            where (:nivel is null or lower(o.nivel) = lower(:nivel))
              and (:modalidade is null or lower(o.modalidade) = lower(:modalidade))
              and (:tipoContrato is null or lower(o.tipoContrato) = lower(:tipoContrato))
              and (:termo is null or lower(o.titulo) like lower(concat('%', :termo, '%'))
                   or lower(o.descricao) like lower(concat('%', :termo, '%'))
                   or lower(coalesce(o.requisitos, '')) like lower(concat('%', :termo, '%')))
            order by o.dataPublicacao desc, o.id desc
            """)
    List<OfertaEmprego> searchFiltered(
            @Param("nivel") String nivel,
            @Param("modalidade") String modalidade,
            @Param("tipoContrato") String tipoContrato,
            @Param("termo") String termo);
}
