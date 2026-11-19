package com.aluno.projetoPro01.projection;
import java.time.LocalDateTime;
public interface NoticiaSummary { Long getId(); String getTitulo(); String getAutor(); String getCategoria(); LocalDateTime getDataPublicacao(); }
