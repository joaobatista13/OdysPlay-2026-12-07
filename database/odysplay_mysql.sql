-- =============================================================================
-- ODYSPLAY WEB - SCRIPT RELACIONAL MYSQL 8+ / HEIDISQL
-- Faculdade Municipal de Palhoça (FMP) - Tecnologia em ADS
-- Banco de dados: odysplay_db
--
-- COMO EXECUTAR NO HEIDISQL:
--   1. Conecte-se ao servidor MySQL local (localhost:3306).
--   2. Abra este arquivo no HeidiSQL (Arquivo -> Carregar arquivo SQL) e execute.
--   3. Este script é idempotente: utiliza IF NOT EXISTS para NÃO apagar dados
--      existentes e espelha exatamente o mapeamento JPA/Hibernate (ddl-auto=update).
--
-- HIBERNATE vs EXECUCAO MANUAL NO HEIDISQL:
--   - Com spring.jpa.hibernate.ddl-auto=update, o Hibernate cria/adiciona
--     automaticamente novas tabelas e colunas ao iniciar a aplicacao.
--   - Este script documentado garante no HeidiSQL a criacao explicita de
--     indices, chaves estrangeiras com ON DELETE CASCADE/SET NULL e restricoes
--     de unicidade, alem de permitir criar o schema antes de subir o backend.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS `odysplay_db`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE `odysplay_db`;

-- =============================================================================
-- 1. TABELAS PRINCIPAIS
-- =============================================================================

-- 1.1. User (Conta raiz de autenticacao e perfil Gamer)
CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `nome` VARCHAR(100) NOT NULL,
    `username` VARCHAR(50) NOT NULL,
    `email` VARCHAR(100) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    `biografia` VARCHAR(255) NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    UNIQUE KEY `uk_user_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 1.2. Perfis vinculados ao User (ROLE_USER, ROLE_DEV, ROLE_EMPRESA, ROLE_ADMIN)
CREATE TABLE IF NOT EXISTS `user_profiles` (
    `user_id` BIGINT NOT NULL,
    `profile` VARCHAR(50) NOT NULL,
    PRIMARY KEY (`user_id`, `profile`),
    KEY `idx_user_profiles_user` (`user_id`),
    CONSTRAINT `fk_user_profiles_user`
        FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 1.3. Dev (Perfil exclusivo de Desenvolvedor de Jogos - 1:0..1 com User)
CREATE TABLE IF NOT EXISTS `dev` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_usuario` BIGINT NOT NULL,
    `especialidade` VARCHAR(50) NOT NULL,
    `data_nascimento` DATE NULL,
    `status` VARCHAR(50) NOT NULL DEFAULT 'DISPONIVEL',
    `github_url` VARCHAR(255) NULL,
    `biografia` VARCHAR(255) NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dev_usuario` (`id_usuario`),
    CONSTRAINT `fk_dev_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 1.4. Empresa (Perfil exclusivo de Estudio/Empresa - 1:0..1 com User)
CREATE TABLE IF NOT EXISTS `empresa` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_usuario` BIGINT NOT NULL,
    `nome_empresa` VARCHAR(100) NOT NULL,
    `descricao` TEXT NULL,
    `cnpj` VARCHAR(18) NULL,
    `website_url` VARCHAR(255) NULL,
    `setor` VARCHAR(50) NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_empresa_usuario` (`id_usuario`),
    UNIQUE KEY `uk_empresa_cnpj` (`cnpj`),
    CONSTRAINT `fk_empresa_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 1.5. Comunidade (Grupos tematicos criados pelos usuarios)
CREATE TABLE IF NOT EXISTS `comunidade` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_usuario` BIGINT NOT NULL,
    `nome` VARCHAR(100) NOT NULL,
    `regras` TEXT NULL,
    `descricao` VARCHAR(255) NOT NULL,
    `data_criacao` DATETIME(6) NOT NULL,
    `topico_principal` VARCHAR(50) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_comunidade_nome` (`nome`),
    KEY `idx_comunidade_usuario` (`id_usuario`),
    KEY `idx_comunidade_topico` (`topico_principal`),
    CONSTRAINT `fk_comunidade_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 1.6. Noticia (Entidade central de Postagens e Noticias: POSTAGEM, NOVIDADES, ATUALIZACOES, LANCAMENTOS)
CREATE TABLE IF NOT EXISTS `noticia` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_usuario` BIGINT NOT NULL,
    `id_comunidade` BIGINT NULL,
    `titulo` VARCHAR(100) NOT NULL,
    `autor` VARCHAR(100) NOT NULL,
    `conteudo` TEXT NOT NULL,
    `data_publicacao` DATETIME(6) NOT NULL,
    `categoria` VARCHAR(50) NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_noticia_usuario` (`id_usuario`),
    KEY `idx_noticia_comunidade` (`id_comunidade`),
    KEY `idx_noticia_categoria` (`categoria`),
    KEY `idx_noticia_data` (`data_publicacao`),
    CONSTRAINT `fk_noticia_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `fk_noticia_comunidade`
        FOREIGN KEY (`id_comunidade`) REFERENCES `comunidade` (`id`)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 1.7. Game (Game Jams organizadas por Empresas e/ou associadas a Devs)
CREATE TABLE IF NOT EXISTS `game` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_dev` BIGINT NULL,
    `id_empresa` BIGINT NULL,
    `nome_game_jam` VARCHAR(100) NOT NULL,
    `tema` VARCHAR(100) NOT NULL,
    `regras` TEXT NOT NULL,
    `descricao_game_jam` TEXT NOT NULL,
    `premios` VARCHAR(255) NULL,
    `data_limite_inscricao` DATE NULL,
    `data_resultado` DATE NULL,
    `max_participantes` INT NULL,
    `tipo` VARCHAR(30) NULL DEFAULT 'PUBLICA',
    PRIMARY KEY (`id`),
    KEY `idx_game_dev` (`id_dev`),
    KEY `idx_game_empresa` (`id_empresa`),
    CONSTRAINT `fk_game_dev`
        FOREIGN KEY (`id_dev`) REFERENCES `dev` (`id`)
        ON DELETE SET NULL,
    CONSTRAINT `fk_game_empresa`
        FOREIGN KEY (`id_empresa`) REFERENCES `empresa` (`id`)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 2. TABELAS RELACIONAIS E DE INTERACAO
-- =============================================================================

-- 2.1. CurtidaNoticia (Curtidas e Favoritos do usuario)
CREATE TABLE IF NOT EXISTS `curtida_noticia` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_usuario` BIGINT NOT NULL,
    `id_noticia` BIGINT NOT NULL,
    `data_curtida` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_curtida_user_noticia` (`id_usuario`, `id_noticia`),
    KEY `idx_curtida_noticia` (`id_noticia`),
    CONSTRAINT `fk_curtida_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `fk_curtida_noticia`
        FOREIGN KEY (`id_noticia`) REFERENCES `noticia` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.2. Comentario (Comentarios em publicacoes e noticias)
CREATE TABLE IF NOT EXISTS `comentario` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_noticia` BIGINT NOT NULL,
    `id_usuario` BIGINT NOT NULL,
    `conteudo` TEXT NOT NULL,
    `data_criacao` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_comentario_noticia` (`id_noticia`),
    KEY `idx_comentario_usuario` (`id_usuario`),
    CONSTRAINT `fk_comentario_noticia`
        FOREIGN KEY (`id_noticia`) REFERENCES `noticia` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `fk_comentario_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.3. ComunidadeMembro (Participacao de usuarios em comunidades)
CREATE TABLE IF NOT EXISTS `comunidade_membro` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_comunidade` BIGINT NOT NULL,
    `id_usuario` BIGINT NOT NULL,
    `data_entrada` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_comunidade_membro` (`id_usuario`, `id_comunidade`),
    KEY `idx_cm_comunidade` (`id_comunidade`),
    CONSTRAINT `fk_cm_comunidade`
        FOREIGN KEY (`id_comunidade`) REFERENCES `comunidade` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `fk_cm_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.4. GameJamInscricao (Inscricoes exclusivas de Devs em Game Jams)
CREATE TABLE IF NOT EXISTS `game_jam_inscricao` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_game` BIGINT NOT NULL,
    `id_dev` BIGINT NOT NULL,
    `nome_projeto` VARCHAR(120) NULL,
    `observacao` VARCHAR(255) NULL,
    `status` VARCHAR(30) NOT NULL DEFAULT 'INSCRITO',
    `data_inscricao` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_game_jam_dev` (`id_game`, `id_dev`),
    KEY `idx_gji_dev` (`id_dev`),
    CONSTRAINT `fk_gji_game`
        FOREIGN KEY (`id_game`) REFERENCES `game` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `fk_gji_dev`
        FOREIGN KEY (`id_dev`) REFERENCES `dev` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.5. Projeto (Portfolio de jogos divulgados pelo perfil Dev)
CREATE TABLE IF NOT EXISTS `projeto` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_dev` BIGINT NOT NULL,
    `nome_jogo` VARCHAR(120) NOT NULL,
    `sinopse` TEXT NOT NULL,
    `generos` VARCHAR(150) NOT NULL,
    `tags` VARCHAR(255) NULL,
    `link_projeto` VARCHAR(255) NULL,
    `data_criacao` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_projeto_dev` (`id_dev`),
    CONSTRAINT `fk_projeto_dev`
        FOREIGN KEY (`id_dev`) REFERENCES `dev` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.6. OfertaEmprego (Vagas publicadas por Empresas)
CREATE TABLE IF NOT EXISTS `oferta_emprego` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_empresa` BIGINT NOT NULL,
    `titulo` VARCHAR(120) NOT NULL,
    `descricao` TEXT NOT NULL,
    `requisitos` TEXT NULL,
    `tipo_contrato` VARCHAR(40) NOT NULL,
    `modalidade` VARCHAR(40) NOT NULL,
    `nivel` VARCHAR(40) NOT NULL,
    `salario` VARCHAR(80) NULL,
    `ativa` BIT(1) NOT NULL DEFAULT b'1',
    `data_publicacao` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_oferta_empresa` (`id_empresa`),
    CONSTRAINT `fk_oferta_empresa`
        FOREIGN KEY (`id_empresa`) REFERENCES `empresa` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.7. Candidatura (Candidaturas de Devs a Ofertas de Emprego)
CREATE TABLE IF NOT EXISTS `candidatura` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_oferta` BIGINT NOT NULL,
    `id_dev` BIGINT NOT NULL,
    `mensagem` TEXT NULL,
    `status` VARCHAR(30) NOT NULL DEFAULT 'ENVIADA',
    `data_candidatura` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_candidatura_oferta_dev` (`id_oferta`, `id_dev`),
    KEY `idx_candidatura_dev` (`id_dev`),
    CONSTRAINT `fk_candidatura_oferta`
        FOREIGN KEY (`id_oferta`) REFERENCES `oferta_emprego` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `fk_candidatura_dev`
        FOREIGN KEY (`id_dev`) REFERENCES `dev` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2.8. Notificacao (Central de notificacoes por cores: SUCESSO, ERRO, AVISO, INFORMATIVO)
CREATE TABLE IF NOT EXISTS `notificacao` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `id_usuario` BIGINT NOT NULL,
    `titulo` VARCHAR(120) NOT NULL,
    `mensagem` TEXT NOT NULL,
    `tipo` VARCHAR(20) NOT NULL DEFAULT 'INFORMATIVO',
    `categoria_evento` VARCHAR(40) NOT NULL DEFAULT 'SISTEMA',
    `lida` BIT(1) NOT NULL DEFAULT b'0',
    `link_referencia` VARCHAR(255) NULL,
    `data_criacao` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_notificacao_usuario_lida` (`id_usuario`, `lida`),
    CONSTRAINT `fk_notificacao_usuario`
        FOREIGN KEY (`id_usuario`) REFERENCES `user` (`id`)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
