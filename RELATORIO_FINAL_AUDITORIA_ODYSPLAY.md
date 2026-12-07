# RELATÓRIO FINAL DE AUDITORIA — ODYSPLAY

**Data da Auditoria:** 2026-12-06  
**Projeto:** OdysPlay — Plataforma do Ecossistema de Jogos Digitais (`com.aluno:projetoPro01`)  
**Stack:** Java 21 · Spring Boot 4.1.2 · Spring Security + JJWT 0.12.6 · Spring Data JPA / Hibernate 7.4.13 · MySQL 8.0 (`odysplay_db`) · HTML5/CSS3/JS (Fetch API)

---

## Quadro Resumo de Auditoria

| Item | Situação | Evidência | Correção necessária |
|---|---|---|---|
| Modelagem | CONCLUÍDO | 6 entidades principais + 8 auxiliares verificadas; mapeamento `VARCHAR` explícito em `User`, `Notificacao` e `Candidatura` | Nenhuma (mantida compatibilidade com `avaliacao_completa.txt`) |
| Banco de dados | CONCLUÍDO | 15 tabelas existentes em `odysplay_db`; `user_profiles.profile` migrado para `VARCHAR(50) NOT NULL`; `uk_empresa_cnpj` criada; `database/odysplay_mysql.sql` validado em banco temporário `odysplay_test_audit` (15 tabelas, 21 FKs) | Nenhuma |
| Autenticação | CONCLUÍDO | `POST /auth/register` (Gamer/Dev/Empresa), `POST /login` com seleção de perfil, `GET /auth/me`, `POST /auth/switch-profile`, `POST /auth/logout`, JWT HS256 validados em `mvn clean test` e `e2e_audit.ps1` | Nenhuma |
| Autorização | CONCLUÍDO | Matriz cruzada de perfis e posse validada no backend (`SecurityConfig`, `@PreAuthorize`, `OwnedResourceAuthorization`, services) com 401/403 comprovados | Nenhuma (corrigido `DELETE /game/*/inscrever` para `DEV` e regras URL-level de `/oferta` e `/projeto`) |
| Backend | CONCLUÍDO | 11 controllers, 11 services, 14 repositories e 15 DTOs auditados; integridade referencial de exclusão garantida em `UserService`, `DevService`, `EmpresaService` | Nenhuma |
| Frontend | CONCLUÍDO | Todas as 16 páginas HTML + `js/api.js`, `js/layout.js`, `css/odysplay.css` retornam HTTP 200; adicionada edição de comunidade, edição de Game Jam, edição/filtros de vagas, tratamento de erros e `normalizeExternalUrl` | Validação visual interativa em navegador (headless/manual) recomendada na entrega final |
| Publicações | CONCLUÍDO | Criação, listagem, detalhes, edição, exclusão, curtidas, comentários e separação `POSTAGEM` vs `NOVIDADES`/`ATUALIZACOES`/`LANCAMENTOS` testadas | Nenhuma |
| Comunidades | CONCLUÍDO | Criação, listagem, detalhes, edição, exclusão, entrar/sair, participantes e posts vinculados testados | Nenhuma |
| Game Jams | CONCLUÍDO | Criação por Empresa, detalhes, organizadores, regras, prêmios, limite, prazos, inscrição exclusiva de Dev, bloqueio de duplicidade e cancelamento testados | Nenhuma |
| Vagas | CONCLUÍDO | Criação por Empresa, filtros (`nivel`, `modalidade`, `tipoContrato`, `q`), candidatura exclusiva de Dev, bloqueio de duplicidade e atualização de status testados | Nenhuma |
| Notificações | CONCLUÍDO | Persistência por tipo (`SUCESSO`, `ERRO`, `AVISO`, `INFORMATIVO`), listagem privada, contagem de não lidas, marcação individual e em lote testadas | Nenhuma |
| Favoritos | CONCLUÍDO | `POST /noticia/{id}/curtir` e `GET /noticia/favoritos` com adição/remoção e persistência validadas | Nenhuma |
| Testes | CONCLUÍDO | `.\mvnw.cmd clean test`: **32/32 aprovados**; `.\mvnw.cmd clean package`: **BUILD SUCCESS**; `scripts/e2e_audit.ps1`: **81/81 cenários aprovados** | Nenhuma |
| Documentação | PARCIAL | Documentos locais do repositório conferidos e rastreados; arquivos acadêmicos externos ("VERSÃO 03", diagramas gráficos UML/MER e casos de uso) não constam na pasta do workspace | Anexar/conferir os arquivos externos na segunda conta, se disponíveis fora do repositório |

---

## 1. Situação Inicial Encontrada na Nova Conta

Ao assumir a continuidade na primeira das duas execuções finais:
- O código-fonte já possuía as entidades principais, entidades auxiliares, controllers, services, JWT com escopo de perfil ativo (`activeProfile`) e frontend web completo em `src/main/resources/static/`.
- Havia alterações acumuladas não commitadas no repositório Git (`git status -s`), incluindo a correção de `user_profiles.profile` (`VARCHAR(50) NOT NULL`), `uk_empresa_cnpj`, validações de domínio, edição de comunidade/Game Jam/vagas no frontend, coleção Postman completa (`postman/OdysPlay_Completa.postman_collection.json`) e o script temporário de auditoria E2E.
- O servidor Spring Boot (`task-226`) havia registrado um erro **HTTP 500** no cenário E2E `POST /oferta/{id}/candidatar` enviado por `EMPRESA` sem corpo JSON (`HttpMediaTypeNotSupportedException` ocorrendo antes da verificação `@PreAuthorize`).

## 2. Alterações Herdadas da Execução Anterior

- Correção de schema em `odysplay_db`: `user_profiles.profile` convertido de `ENUM('ADMIN','USER')` para `VARCHAR(50) NOT NULL` e criação do índice `uk_empresa_cnpj` em `empresa(cnpj)` sem perda de dados.
- Anotações `@Column(..., columnDefinition = "VARCHAR(...)")` em `User.java`, `Notificacao.java` e `Candidatura.java`.
- Validações de e-mail, username, status de Dev (`DISPONIVEL`, `CONTRATADO`, `FREELANCER`), CNPJ (14 dígitos válidos), datas e limite de Game Jam, e limpeza de referências em exclusões (`UserService`, `DevService`, `EmpresaService`).
- Correção em `SecurityConfig.java` para permitir `DELETE /game/*/inscrever` ao perfil `DEV` sem conflito com `DELETE /game/*` de `ADMIN`/`EMPRESA`.
- Melhorias em `comunidade.html`, `gamejam.html`, `ofertas.html`, `noticias.html`, `post.html`, `perfil.html` e `js/api.js` (`normalizeExternalUrl`).
- Criação da coleção `postman/OdysPlay_Completa.postman_collection.json` e `postman/OdysPlay_Local.postman_environment.json`.

## 3. Etapas Concluídas

1. Recuperação integral do estado do projeto, leitura do log `task-226.log` e identificação exata da causa raiz do erro 500 na rota `POST /oferta/{id}/candidatar`.
2. Adição de regras URL-level em `SecurityConfig.java` para `/oferta/**` e `/projeto/**`, garantindo bloqueio `403 Forbidden` na camada de segurança antes do parsing de payload.
3. Tratamento explícito de `HttpMediaTypeNotSupportedException` (HTTP `415`) e `HttpMessageNotReadableException` (HTTP `400`) em `GlobalExceptionHandler.java`.
4. Regressão automatizada adicionada em `OdysplayPlatformIntegrationTests.java`.
5. Criação do script durável `scripts/e2e_audit.ps1` dentro do projeto.
6. Execução e aprovação integral de `.\mvnw.cmd clean test` (32/32) e `.\mvnw.cmd clean package` (`target/projetoPro01-0.0.1-SNAPSHOT.jar`).
7. Execução completa e aprovação de **81/81 cenários** da auditoria E2E contra o servidor real + MySQL 8.

## 4. Etapas Parcialmente Concluídas

- **Conferência documental externa (Seção 16.1):** Foram conferidos todos os documentos presentes no workspace (`avaliacao_completa.txt`, `avaliacao_conteudo.txt`, `DOCUMENTACAO_JWT_ODYSPLAY.md`, `README.md`, `README_AULA14.md`, `README_AV2.md`, `database/odysplay_mysql.sql`). Documentos externos não armazenados na pasta do projeto ("Documento principal — VERSÃO 03", diagramas gráficos de classes/pacotes/MER e lista formal de casos de uso) não puderam ser inspecionados diretamente por estarem ausentes do diretório.
- **Execução interativa visual em navegador / Postman GUI:** Todos os 16 HTMLs e 3 assets JS/CSS foram validados com HTTP 200 e todas as chamadas REST subjacentes foram validadas via `MockMvc` e `scripts/e2e_audit.ps1`; os JSONs do Postman foram validados sintaticamente (`ConvertFrom-Json`), restando apenas importação visual/execução no aplicativo Postman e inspeção visual em browser se desejado na apresentação.

## 5. Classes Verificadas

### Entidades Principais
- [`User`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/User.java) (`user` + `user_profiles`): representa Gamer (`ROLE_USER`) e conta raiz de autenticação; validada persistência, unicidade de `username`/`email`, ocultação de `password` (`WRITE_ONLY`) e exclusão em cascata segura.
- [`Dev`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Dev.java) (`dev`): relação `1:0..1` com `User`, status validado (`DISPONIVEL`, `CONTRATADO`, `FREELANCER`), `dataNascimento` anterior à data atual no cadastro Dev.
- [`Empresa`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Empresa.java) (`empresa`): relação `1:0..1` com `User`, CNPJ único (`uk_empresa_cnpj`) e validado.
- [`Noticia`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Noticia.java) (`noticia`): entidade unificada para publicações (`POSTAGEM`) e notícias (`NOVIDADES`, `ATUALIZACOES`, `LANCAMENTOS`), com vínculo `ManyToOne` opcional à `Comunidade`.
- [`Comunidade`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Comunidade.java) (`comunidade`): nome único, criador `User`, regras, descrição e tópico principal.
- [`Game`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Game.java) (`game`): representa Game Jams organizadas por `Empresa` (ou associadas a `Dev`/`ADMIN`), com `tema`, `regras`, `premios`, `dataLimiteInscricao`, `dataResultado` e `maxParticipantes`.

## 6. Entidades Auxiliares Implementadas

- [`ComunidadeMembro`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/ComunidadeMembro.java) (`comunidade_membro`): participação N:N com unicidade `(id_usuario, id_comunidade)`.
- [`CurtidaNoticia`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/CurtidaNoticia.java) (`curtida_noticia`): curtidas/favoritos com unicidade `(id_usuario, id_noticia)`.
- [`Comentario`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Comentario.java) (`comentario`): comentários em `Noticia` vinculados a `User`.
- [`GameJamInscricao`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/GameJamInscricao.java) (`game_jam_inscricao`): inscrições exclusivas de `Dev` em `Game` com unicidade `(id_game, id_dev)`.
- [`Projeto`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Projeto.java) (`projeto`): portfólio de jogos divulgados por `Dev`.
- [`OfertaEmprego`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/OfertaEmprego.java) (`oferta_emprego`): vagas publicadas por `Empresa`.
- [`Candidatura`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Candidatura.java) (`candidatura`): candidaturas de `Dev` a `OfertaEmprego` com unicidade `(id_oferta, id_dev)` e `StatusCandidaturaEnum`.
- [`Notificacao`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/src/main/java/com/aluno/projetoPro01/models/Notificacao.java) (`notificacao`): central persistida com `TipoNotificacaoEnum` (`SUCESSO`, `ERRO`, `AVISO`, `INFORMATIVO`).

## 7. Relacionamentos Conferidos

- `User` → `Dev` (`1:0..1`), `User` → `Empresa` (`1:0..1`), `User` → `Noticia` (`1:N`), `User` → `Comunidade` (`1:N`).
- `Comunidade` → `Noticia` (`1:N`, opcional com `SET NULL` na exclusão da comunidade).
- `User` ↔ `Comunidade` (`N:N` via `ComunidadeMembro`), `User` ↔ `Noticia` (`N:N` via `CurtidaNoticia` e `1:N` em `Comentario`).
- `Empresa` → `Game` (`1:N`), `Dev` → `Game` (`1:N`), `Game` ↔ `Dev` (`N:N` via `GameJamInscricao`).
- `Dev` → `Projeto` (`1:N`), `Empresa` → `OfertaEmprego` (`1:N`), `OfertaEmprego` ↔ `Dev` (`N:N` via `Candidatura`).
- `User` → `Notificacao` (`1:N`).
- Todos os relacionamentos foram testados sem erros de serialização JSON/recursão infinita ou `LazyInitializationException` graças ao uso de DTOs específicos (`*ResponseDTO`) nos controllers.

## 8. Tabelas do Banco (`odysplay_db`)

15 tabelas confirmadas no MySQL 8.0 (`odysplay_db`) e espelhadas em [`database/odysplay_mysql.sql`](file:///c:/Users/joaov/Downloads/OdysPlay_Aula15_Completo/odysplay_completo_CORS_frontend/odysplay_completo/database/odysplay_mysql.sql):
`user`, `user_profiles`, `dev`, `empresa`, `comunidade`, `noticia`, `game`, `curtida_noticia`, `comentario`, `comunidade_membro`, `game_jam_inscricao`, `projeto`, `oferta_emprego`, `candidatura`, `notificacao`.

Validação prática do script SQL executada em banco separado `odysplay_test_audit` (15 tabelas criadas, 21 constraints FK verificadas, banco temporário removido ao final).

## 9. Endpoints Testados

- **Auth:** `POST /auth/register`, `POST /login`, `GET /auth/me`, `POST /auth/switch-profile`, `POST /auth/logout`
- **User / Perfil:** `POST /user`, `GET /user/{id}`, `PUT /user/{id}`, `DELETE /user/{id}`, `GET /user` (`ADMIN`), `GET /user/{id}/noticias`, `GET /user/{id}/comunidades`, `GET /perfil/{userId}`, `GET /user/test-protegido`
- **Dev / Projeto:** `GET/POST /dev`, `GET/PUT/DELETE /dev/{id}`, `GET /dev/{id}/games`, `GET /dev/{id}/projetos`, `GET /dev/me/inscricoes`, `GET /dev/me/candidaturas`, `GET/POST /projeto`, `DELETE /projeto/{id}`
- **Empresa:** `GET/POST /empresa`, `GET/PUT/DELETE /empresa/{id}`, `GET /empresa/{id}/games`, `GET /empresa/{id}/ofertas`
- **Notícia / Curtidas / Comentários / Favoritos / Recomendações:** `GET/POST /noticia`, `GET /noticia/recomendados`, `GET /noticia/favoritos`, `GET/PUT/DELETE /noticia/{id}`, `POST /noticia/{id}/curtir`, `GET/POST /noticia/{id}/comentarios`, `DELETE /noticia/{noticiaId}/comentarios/{comentarioId}`
- **Comunidade:** `GET/POST /comunidade`, `GET /comunidade/minhas`, `GET/PUT/DELETE /comunidade/{id}`, `POST /comunidade/{id}/entrar`, `DELETE /comunidade/{id}/sair`, `GET /comunidade/{id}/membros`
- **Game Jam:** `GET/POST /game`, `GET/PUT/DELETE /game/{id}`, `GET /game/{id}/organizadores`, `POST/DELETE /game/{id}/inscrever`, `GET /game/{id}/inscricoes`
- **Vagas & Candidaturas:** `GET/POST /oferta`, `GET/PUT/DELETE /oferta/{id}`, `POST /oferta/{id}/candidatar`, `GET /oferta/{id}/candidaturas`, `PATCH /oferta/candidatura/{candidaturaId}/status`
- **Notificações:** `GET /notificacao`, `PATCH /notificacao/{id}/lida`, `PATCH /notificacao/ler-todas`

## 10. Páginas Verificadas

Todas as 16 páginas HTML + 3 recursos estáticos retornaram HTTP 200 e foram auditados quanto a links, formulários, validações e chamadas `apiRequest`:
`index.html`, `login.html`, `signup.html`, `home.html`, `post.html`, `noticias.html`, `comunidades.html`, `comunidade.html`, `gamejams.html`, `gamejam.html`, `ofertas.html`, `recomendados.html`, `favoritos.html`, `notificacoes.html`, `perfil.html`, `dashboard.html`, `js/api.js`, `js/layout.js`, `css/odysplay.css`.

## 11. Funcionalidades Aprovadas

Todas as funcionalidades de cadastro dos 3 perfis, login com seleção e troca de perfil, publicações, notícias por categoria, curtidas/favoritos, comentários, comunidades, Game Jams (criação, organizadores, inscrição, cancelamento, limite e prazo), vagas e candidaturas, notificações com cores semânticas, recomendações e perfil público/privado foram aprovadas nos testes automatizados e E2E.

## 12. Funcionalidades com Erro (Corrigidas Durante a Auditoria)

1. **`user_profiles.profile` como `ENUM('ADMIN','USER')` em `odysplay_db`** → Causava HTTP 500 ao cadastrar `DEV` ou `EMPRESA`. **Corrigido** com `ALTER TABLE` não destrutivo e anotação `VARCHAR(50)` em `User.java`.
2. **`DELETE /game/{id}/inscrever` bloqueado com 403 para `DEV`** → Causado por regra `/game/**` em `SecurityConfig.java`. **Corrigido** para `/game/*` (`ADMIN`/`EMPRESA`) e `/game/*/inscrever` (`DEV`).
3. **`POST /oferta/{id}/candidatar` sem `Content-Type` retornava 500 para `EMPRESA`** → Causado por resolução de `@RequestBody` ocorrer antes de `@PreAuthorize` e ausência de handler para `HttpMediaTypeNotSupportedException`. **Corrigido** com regras URL-level em `SecurityConfig.java` e handlers 415/400 em `GlobalExceptionHandler.java`.

## 13. Resultado dos Testes Maven

- **`.\mvnw.cmd clean test`**: **32 testes executados, 0 falhas, 0 erros, 0 ignorados (`BUILD SUCCESS`)** — 26 em `SecurityIntegrationTests` + 6 em `OdysplayPlatformIntegrationTests`.
- **`.\mvnw.cmd clean package`**: **32/32 aprovados (`BUILD SUCCESS`)**, gerando `target/projetoPro01-0.0.1-SNAPSHOT.jar`.

## 14. Resultado dos Testes Manuais / E2E (`scripts/e2e_audit.ps1`)

Executados **81 cenários** em execução real contra `http://localhost:8080` conectado ao MySQL 8 (`odysplay_db`):
- **81 aprovados, 0 reprovados (`TODOS_APROVADOS=True`)**, incluindo limpeza das 3 contas de teste ao final (`DELETE /user/{id}` -> 204).

## 15. Problemas de Segurança Encontrados e Corrigidos

- Bloqueio URL-level na `SecurityFilterChain` para `POST/PUT/DELETE /oferta/**`, `GET /oferta/*/candidaturas`, `PATCH /oferta/candidatura/*/status`, `POST /oferta/*/candidatar`, `POST/DELETE /projeto/**` e `POST/DELETE /game/*/inscrever`, evitando que requisições sem permissão ou sem `Content-Type` alcancem a camada MVC.
- Sanitização de URLs externas no frontend (`normalizeExternalUrl`) impedindo links relativos quebrados e esquemas `javascript:`.

## 16. Matriz de Rastreabilidade e Divergências entre Documentação e Código

### Matriz de Rastreabilidade

| Requisito | Funcionalidade | Classe Principal | Endpoint | Tabela | Página Frontend | Resultado do Teste | Situação Final |
|---|---|---|---|---|---|---|---|
| RF01 - Conta Gamer/User | Cadastro, login, edição e exclusão | `User`, `UserService`, `AuthService` | `POST /auth/register`, `POST /user`, `/user/{id}` | `user`, `user_profiles` | `signup.html`, `login.html`, `perfil.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF02 - Perfil Dev | Cadastro, edição, projetos e portfólio | `Dev`, `DevService`, `ProjetoService` | `/dev/**`, `/projeto/**` | `dev`, `projeto` | `signup.html`, `perfil.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF03 - Perfil Empresa | Cadastro, edição, dados institucionais | `Empresa`, `EmpresaService` | `/empresa/**` | `empresa` | `signup.html`, `perfil.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF04 - Autenticação JWT e Troca de Perfil | Login, escopo `activeProfile`, switch, logout | `JWTUtil`, `JWTAuthenticationFilter`, `AuthController` | `POST /login`, `GET /auth/me`, `POST /auth/switch-profile` | `user`, `user_profiles` | `login.html`, `js/layout.js`, `perfil.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF05 - Publicações e Notícias | Feed, categorias, detalhes, edição e exclusão | `Noticia`, `NoticiaService`, `NoticiaController` | `/noticia/**` | `noticia` | `home.html`, `noticias.html`, `post.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF06 - Curtidas, Favoritos e Comentários | Curtir/descurtir, favoritos, comentar/excluir | `CurtidaNoticia`, `Comentario`, `NoticiaService` | `POST /noticia/{id}/curtir`, `/favoritos`, `/comentarios` | `curtida_noticia`, `comentario` | `home.html`, `post.html`, `favoritos.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF07 - Recomendações | Ordenação por engajamento, comunidades e Dev | `NoticiaService`, `NoticiaController` | `GET /noticia/recomendados` | `noticia`, `curtida_noticia`, `comentario` | `recomendados.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF08 - Comunidades | CRUD, entrar/sair, membros, posts internos | `Comunidade`, `ComunidadeMembro`, `ComunidadeService` | `/comunidade/**` | `comunidade`, `comunidade_membro` | `comunidades.html`, `comunidade.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF09 - Game Jams | CRUD Empresa, organizadores, inscrição Dev | `Game`, `GameJamInscricao`, `GameService` | `/game/**` | `game`, `game_jam_inscricao` | `gamejams.html`, `gamejam.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF10 - Vagas e Candidaturas | CRUD vaga Empresa, filtros, candidatura Dev | `OfertaEmprego`, `Candidatura`, `OfertaEmpregoService` | `/oferta/**` | `oferta_emprego`, `candidatura` | `ofertas.html`, `perfil.html` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| RF11 - Notificações | Central com 4 tipos/cores e leitura | `Notificacao`, `NotificacaoService` | `/notificacao/**` | `notificacao` | `notificacoes.html`, `js/layout.js` | 32/32 Maven + E2E OK | **CONCLUÍDO** |
| Doc Externa (VERSÃO 03 / UML / MER gráfico) | Conferência contra documentos externos fora da pasta | — | — | — | — | Arquivos não presentes no workspace | **PARCIAL** |

### Divergências Documentação vs Código
- `avaliacao_completa.txt` define `dev.data_nascimento` como `NOT NULL`, enquanto a entidade `Dev.java` permite `null` para manter compatibilidade com os testes de `POST /dev` simplificados da própria avaliação (`{ "idUsuario": 1, "especialidade": "Unity" }`); no registro completo `POST /auth/register` (`DEV`), a data é obrigatória e validada como anterior à data atual.
- A validação de CNPJ verifica 14 dígitos numéricos válidos (rejeitando sequências repetidas como `00.000.000/0000-00`), mantendo compatibilidade com os CNPJs fictícios usados nos testes da própria especificação (`12.345.678/0001-90`).
- O projeto utiliza **Java 21** em `pom.xml` (em coerência com o ambiente instalado Java 21.0.12.1), enquanto `README_AULA14.md` mencionava JDK 25 em versão anterior.

## 17. Pendências Restantes

1. Conferência opcional contra os documentos acadêmicos externos ("VERSÃO 03", diagramas gráficos UML/MER) caso existam fora da pasta do projeto.
2. Execução visual/manual opcional no navegador e importação da coleção `postman/OdysPlay_Completa.postman_collection.json` no aplicativo Postman para demonstração em sala.

## 18. Instruções para Executar e Demonstrar o Projeto

1. Garanta que o serviço **MySQL 8** esteja ativo na porta `3306` com o banco `odysplay_db` (credenciais em `src/main/resources/application.properties`).
2. Rode os testes e empacote:
   ```powershell
   .\mvnw.cmd clean test
   .\mvnw.cmd clean package
   ```
3. Inicie a aplicação:
   ```powershell
   java -jar target\projetoPro01-0.0.1-SNAPSHOT.jar
   ```
   Ou via Maven: `.\mvnw.cmd spring-boot:run`.
4. Acesse no navegador: `http://localhost:8080/index.html`.
5. Para rodar a auditoria E2E automatizada com o servidor ativo:
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\e2e_audit.ps1
   ```
