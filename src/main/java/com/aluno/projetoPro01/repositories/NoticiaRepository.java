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
    @Query("select n.id as id, n.titulo as titulo, n.autor as autor, n.categoria as categoria, n.dataPublicacao as dataPublicacao from Noticia n")
    List<NoticiaSummary> findAllSummary();
    @Query("select n.id as id, n.titulo as titulo, n.autor as autor, n.categoria as categoria, n.dataPublicacao as dataPublicacao from Noticia n where n.user.id = :userId")
    List<NoticiaSummary> findSummaryByUserId(@Param("userId") Long userId);
}
