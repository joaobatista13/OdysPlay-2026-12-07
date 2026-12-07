# OdysPlay Web — Plataforma do Ecossistema de Jogos Digitais

Projeto acadêmico desenvolvido para a **Faculdade Municipal de Palhoça (FMP)** no curso de **Tecnologia em Análise e Desenvolvimento de Sistemas (TADS)**, integrando backend REST em **Java 21 + Spring Boot**, persistência relacional em **MySQL** (administrável pelo **HeidiSQL**), segurança stateless com **Spring Security + JWT** e frontend web responsivo em **HTML5, CSS3 e JavaScript (Fetch API)**.

---

## 🛠️ Tecnologias Utilizadas

### Backend
* **Java 21 (LTS)**
* **Spring Boot 4.1.2**
* **Spring Web** (API RESTful)
* **Spring Data JPA / Hibernate** (ORM e persistência relacional)
* **Spring Security + JJWT 0.12.6** (Autenticação stateless via JWT HS256 e controle por perfil)
* **BCrypt** (`BCryptPasswordEncoder` para hash seguro de senhas)
* **Spring Boot Starter Validation** (Bean Validation)
* **Lombok** e **Maven** (`mvnw` / `mvnw.cmd`)

### Banco de Dados
* **MySQL 8.x** (`odysplay_db`)
* **HeidiSQL** (Administração visual, execução de scripts e inspeção relacional)
* Script documentado em [`database/odysplay_mysql.sql`](database/odysplay_mysql.sql)

### Frontend
* **HTML5, CSS3 e JavaScript puro**
* **Fetch API** comunicando diretamente com o backend REST
* **Identidade Visual Hextech OdysPlay**:
  * Azul Cósmico `#122C45` · Azul Metálico `#072946` · Dourado Nobre `#D4AF37`
  * Esmeralda Ciano `#4DDDE0` · Turquesa `#00D9C0` · Vermelho Sangue `#AF0000`

---

## 📁 Estrutura do Projeto

```text
odysplay_completo/
├── database/
│   └── odysplay_mysql.sql            # Script SQL compatível com MySQL / HeidiSQL
├── src/main/java/com/aluno/projetoPro01/
│   ├── ProjetoPro01Application.java
│   ├── configs/                      # SecurityConfig, WebConfig, DatabaseSeeder
│   ├── controllers/                  # Auth, User, Perfil, Dev, Empresa, Noticia, Comunidade, Game, Projeto, OfertaEmprego, Notificacao
│   ├── dto/                          # DTOs de entrada/saída (sem expor senhas)
│   ├── exceptions/                   # ErrorResponse e GlobalExceptionHandler
│   ├── models/                       # Entidades JPA + enums (ProfileEnum, TipoNotificacaoEnum, StatusCandidaturaEnum)
│   ├── projection/                   # NoticiaSummary e ComunidadeSummary
│   ├── repositories/                 # Repositórios Spring Data JPA
│   ├── security/                     # JWTUtil, JWTAuthenticationFilter, JWTAuthorizationFilter, OwnedResourceAuthorization, UserSpringSecurity
│   └── services/                     # Regras de negócio e validações
├── src/main/resources/
│   ├── application.properties        # Configuração MySQL, JPA e JWT
│   └── static/                       # Frontend completo (index, login, signup, home, post, noticias, comunidades, comunidade, gamejams, gamejam, ofertas, recomendados, favoritos, notificacoes, perfil)
└── src/test/java/com/aluno/projetoPro01/
    ├── SecurityIntegrationTests.java
    └── OdysplayPlatformIntegrationTests.java
```

---

## 🗄️ Entidades e Relacionamentos

### Os Três Tipos de Usuário
* **`User` (`user` + `user_profiles`)**: Conta raiz de autenticação (e-mail e username únicos) e perfil **Gamer** (`ROLE_USER`), além de suporte a `ROLE_ADMIN`.
* **`Dev` (`dev`)**: Perfil exclusivo de **Desenvolvedor** (`ROLE_DEV`, relação `1:0..1` com `User`). Possui especialidade, data de nascimento, status (`DISPONIVEL`, `FREELANCER`, `CONTRATADO`), GitHub e biografia.
* **`Empresa` (`empresa`)**: Perfil exclusivo de **Empresa / Estúdio** (`ROLE_EMPRESA`, relação `1:0..1` com `User`). Possui nome da empresa, CNPJ único, setor, website e descrição.

### Conteúdo, Comunidades, Game Jams, Vagas e Interações
* **`Noticia` (`noticia`)**: Entidade unificada de **Postagens e Notícias**, diferenciadas por `categoria` (`POSTAGEM`, `NOVIDADES`, `ATUALIZACOES`, `LANCAMENTOS`) e vínculo opcional com `Comunidade` (`id_comunidade`).
* **`Comunidade` (`comunidade`)** e **`ComunidadeMembro` (`comunidade_membro`)**: Grupos temáticos criados por usuários e participação N:N.
* **`CurtidaNoticia` (`curtida_noticia`)**: Curtidas por usuário e publicação (alimentam também a tela **Favoritos**).
* **`Comentario` (`comentario`)**: Comentários vinculados à `Noticia` e ao `User`.
* **`Game` (`game`)** e **`GameJamInscricao` (`game_jam_inscricao`)**: Game Jams organizadas por `Empresa` e inscrições exclusivas de `Dev` (impedindo duplicidade).
* **`Projeto` (`projeto`)**: Portfólio de jogos divulgados por `Dev`.
* **`OfertaEmprego` (`oferta_emprego`)** e **`Candidatura` (`candidatura`)**: Vagas publicadas por `Empresa` e candidaturas exclusivas de `Dev` com controle de unicidade e status (`ENVIADA`, `EM_ANALISE`, `ACEITA`, `RECUSADA`).
* **`Notificacao` (`notificacao`)**: Central persistida com tipos/cores (`SUCESSO` Turquesa/Verde, `ERRO` Vermelho, `AVISO` Amarelo, `INFORMATIVO` Dourado).

---

## 🐬 Configuração do MySQL e Uso do HeidiSQL

1. Certifique-se de que o serviço do **MySQL 8** esteja rodando na porta `3306`.
2. Confira `src/main/resources/application.properties`:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/odysplay_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
   spring.datasource.username=root
   spring.datasource.password=root
   spring.jpa.hibernate.ddl-auto=update
   ```
3. **Hibernate vs HeidiSQL:**
   * O Hibernate (`ddl-auto=update`) cria/atualiza automaticamente tabelas e colunas durante o boot da aplicação.
   * Para criar o banco manualmente antes da primeira execução ou validar chaves estrangeiras, índices e restrições de unicidade no **HeidiSQL**, abra `database/odysplay_mysql.sql` no HeidiSQL (`Arquivo -> Carregar arquivo SQL`) e execute-o (o script é idempotente com `IF NOT EXISTS` e não apaga dados existentes).
4. **Inspecionar no HeidiSQL:**
   * Conecte-se a `localhost:3306` com seu usuário MySQL e selecione o banco `odysplay_db`.
   * Na aba **Dados** de cada tabela (`user`, `user_profiles`, `dev`, `empresa`, `noticia`, `curtida_noticia`, `comentario`, `comunidade`, `comunidade_membro`, `game`, `game_jam_inscricao`, `projeto`, `oferta_emprego`, `candidatura`, `notificacao`) é possível conferir todas as persistências, FKs e índices.

---

## 🔐 Variáveis de Ambiente

Copie `.env.example` para `.env` se desejar customizar localmente:

* `JWT_SECRET`: chave secreta HMAC-SHA256 com **mínimo de 32 bytes UTF-8** (em desenvolvimento local há fallback em `application.properties`; em produção defina via variável de ambiente).
* `BOOTSTRAP_ADMIN_USERNAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` (opcional, senha mínima de 12 caracteres para criar o primeiro administrador na inicialização).

---

## ▶️ Como Executar e Testar

### Compilar e rodar testes automatizados (JUnit 5 + MockMvc + MySQL)
```powershell
.\mvnw.cmd test
```

### Iniciar a aplicação Web + API REST
```powershell
.\mvnw.cmd spring-boot:run
```
Acesse no navegador: **`http://localhost:8080/index.html`**

---

## 🌐 Principais Endpoints da API REST

### Autenticação e Perfis
* `POST /auth/register` — Cadastro público para `USER` (Gamer), `DEV` ou `EMPRESA`
* `POST /login` — Autenticação (username ou e-mail + seleção opcional de `profile`) -> retorna JWT
* `GET /auth/me` — Dados do usuário autenticado, perfil ativo e perfis disponíveis
* `POST /auth/switch-profile` — Alterna entre perfis realmente cadastrados na conta e emite novo JWT
* `POST /auth/logout` — Encerramento de sessão

### Usuários, Perfis, Devs, Empresas e Projetos
* `POST /user` · `GET /user/{id}` · `PUT /user/{id}` · `DELETE /user/{id}` · `GET /user` (`ADMIN`)
* `GET /perfil/{userId}` — Visualização pública segura do perfil do autor
* `GET/POST /dev` · `GET/PUT/DELETE /dev/{id}` · `GET /dev/{id}/games` · `GET /dev/{id}/projetos` · `GET /dev/me/inscricoes` · `GET /dev/me/candidaturas`
* `GET /projeto` · `POST /projeto` (`DEV`) · `DELETE /projeto/{id}` (`DEV` dono / `ADMIN`)
* `GET/POST /empresa` · `GET/PUT/DELETE /empresa/{id}` · `GET /empresa/{id}/games` · `GET /empresa/{id}/ofertas`

### Publicações, Notícias, Curtidas, Comentários e Comunidades
* `GET /noticia` (`?categoria=`, `?comunidadeId=`, `?q=`) · `GET /noticia/recomendados` · `GET /noticia/favoritos` · `GET /noticia/{id}`
* `POST /noticia` · `PUT /noticia/{id}` (`204`) · `DELETE /noticia/{id}` (`204`)
* `POST /noticia/{id}/curtir` · `GET/POST /noticia/{id}/comentarios` · `DELETE /noticia/{noticiaId}/comentarios/{comentarioId}`
* `GET /comunidade` (`?topico=`, `?q=`) · `GET /comunidade/minhas` · `GET /comunidade/{id}` · `POST /comunidade` · `PUT/DELETE /comunidade/{id}`
* `POST /comunidade/{id}/entrar` · `DELETE /comunidade/{id}/sair` · `GET /comunidade/{id}/membros`

### Game Jams, Ofertas de Emprego e Notificações
* `GET /game` · `GET /game/{id}` · `GET /game/{id}/organizadores` · `POST /game` (`EMPRESA`/`ADMIN`) · `PUT/DELETE /game/{id}`
* `POST /game/{id}/inscrever` (`DEV`) · `DELETE /game/{id}/inscrever` (`DEV`) · `GET /game/{id}/inscricoes`
* `GET /oferta` (`?nivel=`, `?modalidade=`, `?tipoContrato=`, `?q=`) · `POST /oferta` (`EMPRESA`/`ADMIN`) · `PUT/DELETE /oferta/{id}`
* `POST /oferta/{id}/candidatar` (`DEV`) · `GET /oferta/{id}/candidaturas` (`EMPRESA` dona) · `PATCH /oferta/candidatura/{candidaturaId}/status`
* `GET /notificacao` · `PATCH /notificacao/{id}/lida` · `PATCH /notificacao/ler-todas`

---

## ✅ Checklist de Funcionalidades Implementadas

- [x] Três tipos de usuário distintos (`User`/Gamer, `Dev`, `Empresa`) + `Admin`
- [x] Cadastro completo para os 3 perfis e autenticação JWT com seleção e troca de perfil ativo validada no backend
- [x] Entidade unificada `Noticia` com categorias (`POSTAGEM`, `NOVIDADES`, `ATUALIZACOES`, `LANCAMENTOS`) e vínculo opcional à comunidade
- [x] Curtidas (Favoritos) e Comentários persistidos no MySQL
- [x] Comunidades (criação, busca, entrar/sair, participantes, publicações internas)
- [x] Game Jams (criação/gestão por `Empresa`, inscrição exclusiva de `Dev` sem duplicidade)
- [x] Projetos de portfólio exclusivos de `Dev`
- [x] Ofertas de emprego (`Empresa` publica e gerencia candidatos; `Dev` visualiza e se candidata sem duplicação, com mudança visual Vermelho → Turquesa/Verde)
- [x] Central de Notificações persistida com cores semânticas (Verde, Vermelho, Amarelo, Dourado) e marcação como lida
- [x] Script SQL MySQL documentado para HeidiSQL (`database/odysplay_mysql.sql`)
- [x] Suíte de testes automatizados de integração (`SecurityIntegrationTests` + `OdysplayPlatformIntegrationTests` — 32/32 aprovados)
- [x] Coleção Postman completa (`postman/OdysPlay_Completa.postman_collection.json` + `postman/OdysPlay_Local.postman_environment.json`)
- [x] Auditoria ponta a ponta automatizada (`scripts/e2e_audit.ps1` — 81/81 cenários aprovados) e relatórios (`RELATORIO_FINAL_AUDITORIA_ODYSPLAY.md`, `RELATORIO_CONTINUIDADE_ODYSPLAY.md`)

