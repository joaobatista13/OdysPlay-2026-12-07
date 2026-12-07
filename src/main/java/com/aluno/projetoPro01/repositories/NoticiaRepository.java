package com.aluno.projetoPro01.repositories;

import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.projection.NoticiaSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NoticiaRepository extends JpaRepository<Noticia, Long> {
    List<Noticia> findByUserId(Long userId);
    List<Noticia> findByUser_Id(Long userId);
    List<Noticia> findByUser_IdOrderByDataPublicacaoDesc(Long userId);
    List<Noticia> findAllByOrderByDataPublicacaoDesc();
    List<Noticia> findByCategoriaIgnoreCaseOrderByDataPublicacaoDesc(String categoria);
    List<Noticia> findByCategoriaInIgnoreCaseOrderByDataPublicacaoDesc(List<String> categorias);
    List<Noticia> findByComunidade_IdOrderByDataPublicacaoDesc(Long comunidadeId);

    @Query("""
            select n from Noticia n
            where (:categoria is null or upper(n.categoria) = upper(:categoria))
              and (:comunidadeId is null or n.comunidade.id = :comunidadeId)
              and (:termo is null or lower(n.titulo) like lower(concat('%', :termo, '%'))
                   or lower(n.conteudo) like lower(concat('%', :termo, '%'))
                   or lower(n.autor) like lower(concat('%', :termo, '%')))
            order by n.dataPublicacao desc, n.id desc
            """)
    List<Noticia> searchFiltered(
            @Param("categoria") String categoria,
            @Param("comunidadeId") Long comunidadeId,
            @Param("termo") String termo);

    @Query("select n.id as id, n.titulo as titulo, n.autor as autor, n.categoria as categoria, n.dataPublicacao as dataPublicacao from Noticia n order by n.dataPublicacao desc")
    List<NoticiaSummary> findAllSummary();

    @Query("select n.id as id, n.titulo as titulo, n.autor as autor, n.categoria as categoria, n.dataPublicacao as dataPublicacao from Noticia n where n.user.id = :userId order by n.dataPublicacao desc")
    List<NoticiaSummary> findSummaryByUserId(@Param("userId") Long userId);
}
