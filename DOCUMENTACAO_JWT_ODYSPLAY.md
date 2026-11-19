# DOCUMENTAÇÃO DA ATIVIDADE DE SEGURANÇA JWT — PROJETO ODYSPLAY

---

## 1. Objetivo da Implementação

Esta atividade tem como objetivo dotar a API REST da plataforma **Odysplay** de um mecanismo robusto, seguro e padronizado de **Autenticação e Autorização baseada em tokens JWT (JSON Web Token)**, utilizando o Spring Security no **Spring Boot 4.1.2** com **Java 25**.

A arquitetura implementada opera sob o modelo **stateless**: o servidor não retém sessões de usuário em memória (`SessionCreationPolicy.STATELESS`), eliminando overhead de estado no backend e permitindo que qualquer requisição a rotas protegidas comprove sua identidade por meio de um token assinado digitalmente com algoritmo **HMAC-SHA256 (HS256)**.

---

## 2. Estrutura das Classes do Sistema de Segurança

Todas as classes foram integradas ao pacote oficial do projeto (`com.aluno.projetoPro01`), preservando a arquitetura pré-existente e as entidades de negócio (`User`, `Game`, `Dev`, `Empresa`, `Comunidade`, `Noticia`):

```
src/main/java/com/aluno/projetoPro01/
├── configs/
│   ├── SecurityConfig.java          # Configuração mestre do Spring Security, CORS e filtros
│   └── WebConfig.java               # Mapeamentos CORS para o Spring MVC
├── exceptions/
│   ├── ErrorResponse.java           # DTO padronizado para respostas JSON de erro (401, 403, 404, 500)
│   └── GlobalExceptionHandler.java  # Tratamento global de exceções da API
├── models/
│   ├── User.java                    # Entidade JPA real de usuários
│   └── enums/
│       └── ProfileEnum.java         # Perfis de autorização (ROLE_USER, ROLE_ADMIN)
├── repositories/
│   └── UserRepository.java          # Consultas ao banco MySQL (findByUsername, findByEmail)
├── security/
│   ├── JWTAuthenticationFilter.java # Filtro do endpoint POST /login (validação de credenciais e emissão de JWT)
│   ├── JWTAuthorizationFilter.java  # Filtro OncePerRequestFilter (validação de Bearer token em cada requisição)
│   ├── JWTUtil.java                 # Utilitário criptográfico JJWT 0.12.6 (geração, validação e extração)
│   └── UserSpringSecurity.java      # Implementação de UserDetails do Spring Security
└── services/
    ├── UserDetailsServiceImpl.java  # Implementação de UserDetailsService do Spring Security
    └── UserService.java             # Regras de negócio e hashing de senhas com BCrypt
```

---

## 3. Descrição Detalhada dos Componentes

### 3.1. `UserDetailsServiceImpl.java`
* **Localização**: `com.aluno.projetoPro01.services`
* **Interface**: `org.springframework.security.core.userdetails.UserDetailsService`
* **Responsabilidade**: Carrega o usuário do banco de dados MySQL a partir do identificador de login fornecido.
* **Flexibilidade**: Suporta login tanto por `username` quanto por `email` (`findByUsername(login).orElseGet(() -> findByEmail(login))`).
* **Comportamento**: Caso o usuário não seja localizado, lança `UsernameNotFoundException`. Quando encontrado, encapsula os dados na classe `UserSpringSecurity`, carregando as permissões (`GrantedAuthority`, e.g. `ROLE_USER`, `ROLE_ADMIN`).

### 3.2. `UserSpringSecurity.java`
* **Localização**: `com.aluno.projetoPro01.security`
* **Interface**: `UserDetails`
* **Responsabilidade**: Adapta o modelo de usuário do Odysplay para o contrato exigido pelo Spring Security. Fornece id, username, senha com hash BCrypt e coleção de authorities. Mantém as flags de conta (`isAccountNonExpired`, `isAccountNonLocked`, `isEnabled`) ativas.

### 3.3. `JWTUtil.java`
* **Localização**: `com.aluno.projetoPro01.security`
* **Biblioteca**: JJWT 0.12.6 (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`)
* **Responsabilidade**:
  * Carrega a chave secreta via `${jwt.secret}` e expiração via `${jwt.expiration}` (padrão de 24 horas: 86.400.000 ms).
  * Gera tokens JWT assinados com HS256 (`Keys.hmacShaKeyFor` com `StandardCharsets.UTF_8`).
  * Define `subject` com o username, inclui o email como claim e define `issuedAt` e `expiration`.
  * Nunca inclui a senha no JWT; ela é usada somente para validar o login.
  * Valida tokens contra adulterações e expiração, tratando exceções silenciosamente sem provocar falhas HTTP 500.
  * Disponibiliza método sobrecarregado `generateToken(username, customExpirationMillis)` para testes automatizados de expiração.

### 3.4. `JWTAuthenticationFilter.java`
* **Localização**: `com.aluno.projetoPro01.security`
* **Herança**: `UsernamePasswordAuthenticationFilter`
* **Processamento**: Mapeado explicitamente para o endpoint `POST /login`.
* **Fluxo**:
  1. Lê o payload JSON contendo `username` (ou `email`) e `password` através da classe `LoginRequest`.
  2. Submete o `UsernamePasswordAuthenticationToken` ao `AuthenticationManager`.
  3. O `AuthenticationManager` valida o hash BCrypt da senha contra o banco de dados.
  4. Em caso de **sucesso**:
     * Emite token JWT através do `JWTUtil`.
     * Retorna HTTP `200 OK`.
     * Adiciona o cabeçalho `Authorization: Bearer <token>`.
     * Adiciona o cabeçalho `Access-Control-Expose-Headers: Authorization`.
     * Retorna o corpo JSON: `{"token": "<token>", "type": "Bearer"}`.
  5. Em caso de **falha**:
     * Retorna HTTP `401 Unauthorized`.
     * Retorna corpo JSON seguro: `{"status": 401, "message": "Credenciais inválidas"}`.

### 3.5. `JWTAuthorizationFilter.java`
* **Localização**: `com.aluno.projetoPro01.security`
* **Herança**: `OncePerRequestFilter`
* **Fluxo em cada requisição**:
  1. Intercepta requisições HTTP e inspeciona o cabeçalho `Authorization`.
  2. Verifica se inicia com o prefixo `Bearer `.
  3. Extrai a cadeia de caracteres do token e valida assinatura e expiração via `JWTUtil`.
  4. Extrai o `subject` (username).
  5. Carrega os dados atualizados do usuário via `UserDetailsService`.
  6. Instancia `UsernamePasswordAuthenticationToken` com as `GrantedAuthority` e registra no `SecurityContextHolder`.
  7. Se o token for ausente, malformado, adulterado ou expirado, não injeta autenticação e delega ao Spring Security a decisão de acesso conforme a rota requisitada.

### 3.6. `SecurityConfig.java`
* **Localização**: `com.aluno.projetoPro01.configs`
* **Anotações**: `@Configuration`, `@EnableWebSecurity`, `@EnableMethodSecurity(prePostEnabled = true)`
* **Configurações Chave**:
  * **CORS**: `CorsConfigurationSource` habilitando origens locais (`localhost:5500`, `127.0.0.1:5500`, `localhost:3000`, `localhost:8080`), todos os métodos HTTP (`GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`) e expondo o cabeçalho `Authorization`.
  * **CSRF**: Desabilitado (`csrf.disable()`), adequado para APIs REST puras e stateless.
  * **Sessão**: `SessionCreationPolicy.STATELESS`.
  * **Rotas Públicas**:
    * `POST /login` (autenticação).
    * `POST /user`, `POST /users` (cadastro aberto de novos usuários).
    * `OPTIONS /**` (preflight CORS de navegadores).
    * Arquivos estáticos de frontend e documentação (`/`, `/index.html`, `/test_login_postman.html`, arquivos de coleção do Postman).
  * **Rotas Protegidas**: Todas as demais requisições (`.anyRequest().authenticated()`).
  * **Filtros JWT**:
    * `JWTAuthenticationFilter` registrado em `UsernamePasswordAuthenticationFilter.class`.
    * `JWTAuthorizationFilter` registrado antes (`addFilterBefore`) de `UsernamePasswordAuthenticationFilter.class`.
  * **Tratamento de Exceções**:
    * `AuthenticationEntryPoint`: Retorna HTTP `401 Unauthorized` com JSON estruturado para acessos sem token ou com token inválido.
    * `AccessDeniedHandler`: Retorna HTTP `403 Forbidden` com JSON estruturado para acessos sem permissão de perfil.
  * **Beans Gerenciados**: `PasswordEncoder` (`BCryptPasswordEncoder`) e `AuthenticationManager`.

---

## 4. Configuração da Variável de Ambiente `JWT_SECRET`

O arquivo `src/main/resources/application.properties` foi configurado da seguinte maneira:

```properties
jwt.secret=${JWT_SECRET}
jwt.expiration=86400000
```

`JWT_SECRET` é obrigatório e deve conter pelo menos 32 bytes UTF-8. Não há segredo padrão: a aplicação falha no startup se o valor estiver ausente ou for fraco. Gere um segredo aleatório e armazene-o em variável de ambiente ou em um gerenciador de segredos; nunca o inclua no código ou no Postman.

### Como definir a variável no seu terminal:

* **No Windows (PowerShell):** defina `$env:JWT_SECRET` com um segredo aleatório de pelo menos 32 bytes antes de iniciar a aplicação.

* **No Windows (Prompt de Comando CMD):**
  ```cmd
  set JWT_SECRET=<segredo-aleatorio-com-pelo-menos-32-bytes>
  ```

* **No Linux / macOS (Bash / Zsh):**
  ```bash
  export JWT_SECRET="<segredo-aleatorio-com-pelo-menos-32-bytes>"
  ```

### Bootstrap do administrador

O cadastro público sempre atribui somente `ROLE_USER`. Para criar o primeiro administrador, configure `BOOTSTRAP_ADMIN_USERNAME`, `BOOTSTRAP_ADMIN_EMAIL` e `BOOTSTRAP_ADMIN_PASSWORD` juntos antes da primeira inicialização. A senha deve ter ao menos 12 caracteres e será armazenada com BCrypt. Depois que o usuário administrador for criado, remova as três variáveis. A aplicação não eleva contas existentes automaticamente.

Após iniciar a aplicação, gere o token autenticando o administrador em `POST /login`:

```json
{
  "username": "<admin-username>",
  "email": "<admin-email>",
  "password": "<admin-password>"
}
```

A resposta contém o JWT com `username` (`sub`) e `email`. A senha serve apenas para autenticar e nunca é incluída no token; o payload JWT é codificado, não criptografado.

### Regras de autorização

* Usuários comuns podem consultar e editar apenas a própria conta e o próprio conteúdo de notícias/comunidades.
* A listagem de contas e alterações no catálogo de jogos, desenvolvedores e empresas exigem `ROLE_ADMIN`.
* Requisições com JWT inválido ou expirado retornam `401`; usuário autenticado sem permissão retorna `403`.

---

## 5. Como Executar a Aplicação e os Testes

### 5.1. Pré-requisitos
* Java JDK 25 instalado e configurado no `JAVA_HOME`.
* Servidor MySQL em execução na porta 3306 (banco `odysplay_db`).
* Credenciais do banco configuradas no `application.properties`.

### 5.2. Compilação e Execução dos Testes Automatizados
No terminal do projeto (PowerShell):
```powershell
.\mvnw.cmd test
```
Para verificação e empacotamento completo (JAR):
```powershell
.\mvnw.cmd verify
```

### 5.3. Inicialização da Aplicação
```powershell
.\mvnw.cmd spring-boot:run
```
A aplicação iniciará na porta **8080** (`http://localhost:8080`).

---

## 6. Testes Automatizados Executados e Resultados

Todos os **19 testes de integração** da suíte `SecurityIntegrationTests` foram executados e aprovados com **100% de sucesso (BUILD SUCCESS)**:

| # | Teste | Objetivo | Resultado |
|---|-------|----------|-----------|
| 1 | `testProfileEnum` | Validação de códigos e descrições dos perfis `ROLE_ADMIN` e `ROLE_USER` | **APROVADO** |
| 2 | `testUserSpringSecurity` | Contrato de `UserDetails` e mapeamento de autoridades | **APROVADO** |
| 3 | `testPasswordEncoder` | Criptografia irreversível com BCrypt e conferência de hash | **APROVADO** |
| 4 | `testCreateUserEncryptionAndProfile` | Cadastro com senha criptografada e perfil `ROLE_USER` automático | **APROVADO** |
| 5 | `testPublicRegistrationEndpoint` | Acesso público ao endpoint `POST /user` (HTTP 201 Created) | **APROVADO** |
| 6 | `testProtectedGetUserEndpoint` | Bloqueio de `GET /user/1` sem autenticação (HTTP 401) | **APROVADO** |
| 7 | `testProtectedDeleteUserEndpoint` | Bloqueio de `DELETE /user/1` sem autenticação (HTTP 401) | **APROVADO** |
| 8 | `testProtectedOtherEndpoints` | Bloqueio de `GET /dev/1` sem autenticação (HTTP 401) | **APROVADO** |
| 9 | `testAdminUserProfileLoading` | Associação e carregamento de múltiplos perfis (Admin + User) | **APROVADO** |
| 10 | `testJWTUtilGenerationAndValidation` | Emissão de token, decodificação de subject e validação com `UserDetails` | **APROVADO** |
| 11 | `testJWTUtilRejectsTamperedToken` | Rejeição imediata de tokens com assinatura adulterada | **APROVADO** |
| 12 | `testLoginSuccessWithJwtToken` | Login `POST /login` correto -> 200 OK, cabeçalho e corpo com token | **APROVADO** |
| 13 | `testLoginFailureWrongPassword` | Login com senha incorreta -> 401 Unauthorized e JSON padronizado | **APROVADO** |
| 14 | `testLoginFailureNonexistentUser` | Login com usuário inexistente -> 401 Unauthorized genérico | **APROVADO** |
| 15 | `testProtectedEndpointWithValidJwtToken` | Acesso a `GET /user/{id}` com Bearer token válido -> 200 OK | **APROVADO** |
| 16 | `testProtectedEndpointWithInvalidJwtToken` | Acesso a `GET /user/{id}` com token corrompido -> 401 Unauthorized | **APROVADO** |
| 17 | `testFullAuthenticationAndAuthorizationFlow` | Fluxo fim-a-fim: Registro -> Login -> Acesso com Token -> Acesso sem Token | **APROVADO** |
| 18 | `testExpiredJwtTokenRejected` | Token expirado rejeitado no `JWTUtil` e bloqueado na API (HTTP 401) | **APROVADO** |
| 19 | `testGameEndpointSecurity` | Proteção da rota real `GET /game/1` (401 sem token / 200 ou 404 autenticado) | **APROVADO** |

---

## 7. Roteiro de Testes Obrigatórios no Postman

A coleção oficial está disponível nos arquivos:
* `Odysplay_Postman_Collection.json` (raiz)
* `src/main/resources/static/Odysplay_Postman_Collection.json` (acessível via navegador em `http://localhost:8080/Odysplay_Postman_Collection.json`)
* `Odysplay_Postman_Environment.json`

### Importação no Postman:
1. Abra o Postman.
2. Clique em **Import** e selecione os dois arquivos JSON acima.
3. Selecione o ambiente **Odysplay - Ambiente Local**.

---

### Teste 1 — Login válido
* **Método**: `POST`
* **URL**: `http://localhost:8080/login`
* **Headers**: `Content-Type: application/json`
* **Body (Raw JSON)**:
  ```json
  {
    "username": "{{username}}",
    "password": "{{password}}"
  }
  ```
  *(Cadastre primeiro um usuário em `POST /user` e preencha `username`, `password` e `email` no ambiente do Postman.)*
* **Resultado Esperado**:
  * Status: `200 OK`.
  * Cabeçalho de Resposta: `Authorization: Bearer eyJhbGciOi...`
  * Cabeçalho de Exposição CORS: `Access-Control-Expose-Headers: Authorization`.
  * Corpo de Resposta:
    ```json
    {
      "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ...",
      "type": "Bearer"
    }
    ```
  * O Postman salva automaticamente o token recebido na variável `{{jwt_token}}` através da aba *Tests*.

---

### Teste 2 — Login inválido
* **Método**: `POST`
* **URL**: `http://localhost:8080/login`
* **Headers**: `Content-Type: application/json`
* **Body (Raw JSON)**:
  ```json
  {
    "username": "{{username}}",
    "password": "senha_totalmente_errada_999"
  }
  ```
* **Resultado Esperado**:
  * Status: `401 Unauthorized`.
  * Nenhum cabeçalho `Authorization` emitido.
  * Corpo de Resposta:
    ```json
    {
      "status": 401,
      "message": "Credenciais inválidas"
    }
    ```
  * Mensagem genérica que não revela se o erro foi no login ou na senha.

---

### Teste 3 — Rota protegida com token JWT válido
* **Método**: `GET`
* **URL**: `http://localhost:8080/game/1` (ou `http://localhost:8080/user/1`)
* **Headers**:
  * `Authorization: Bearer {{jwt_token}}`
* **Resultado Esperado**:
  * A requisição atravessa a barreira de segurança com sucesso.
  * Status: `200 OK` (se o recurso existir no banco) ou `404 Not Found` (se o ID 1 ainda não foi cadastrado no banco).
  * O fundamental: **não retorna 401 nem 403**, comprovando que a autenticação foi reconhecida.

---

### Teste 4 — Rota protegida sem token
* **Método**: `GET`
* **URL**: `http://localhost:8080/game/1`
* **Headers**: Nenhum cabeçalho `Authorization`.
* **Resultado Esperado**:
  * Status: `401 Unauthorized`.
  * Corpo de Resposta:
    ```json
    {
      "status": 401,
      "message": "Acesso não autorizado: token JWT ausente, inválido ou expirado."
    }
    ```
  * Acesso expressamente bloqueado pelo Spring Security.

---

### Teste 5 — Token inválido ou adulterado
* **Método**: `GET`
* **URL**: `http://localhost:8080/game/1`
* **Headers**:
  * `Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJoYWNrZXIifQ.ASSINATURA_ADULTERADA_TOTALMENTE_INVALIDA`
* **Resultado Esperado**:
  * Status: `401 Unauthorized`.
  * A biblioteca JJWT rejeita a assinatura criptográfica violada.
  * O contexto de segurança não é populado e o recurso permanece inacessível.

---

### Teste 6 — Token expirado
* **Método**: `GET`
* **URL**: `http://localhost:8080/game/1`
* **Headers**:
  * `Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJqb2dhZG9yX29keXNwbGF5IiwiaWF0IjoxNTE0Nzc0NDAwLCJleHAiOjE1MTQ3NzQ0MDF9.k95v31xL9k89M-e_TOKEN_EXPIRADO_EM_2018_DEMO`
* **Resultado Esperado**:
  * Status: `401 Unauthorized`.
  * O parser JJWT identifica que a data de expiração (`exp`) está no passado.
  * Acesso bloqueado.

---

## 8. Roteiro de Apresentação Oral (4 a 6 Minutos)

Utilize este roteiro durante a apresentação prática para o professor:

### Minuto 0:00 – 0:45 | Introdução e Contexto do Odysplay
> *"Boa noite, professor. Esta é a apresentação da atividade de Segurança com Spring Security e autenticação JWT aplicada à plataforma Odysplay. O Odysplay é uma API REST desenvolvida em Spring Boot 3 e Java 25, responsável por gerenciar usuários, desenvolvedores, empresas, comunidades e jogos. Implementamos uma arquitetura stateless completa, onde toda autenticação ocorre via tokens assinados com algoritmo HMAC-SHA256."*

### Minuto 0:45 – 1:30 | Classes Principais e Carregamento do Usuário
> *"A arquitetura de segurança é composta por cinco componentes principais:
> 1. `UserDetailsServiceImpl`: Implementa `UserDetailsService`, localizando o usuário no MySQL por username ou email e carregando suas credenciais e authorities.
> 2. `JWTUtil`: Responsável por gerar tokens com expiração de 24 horas, validar a assinatura criptográfica e extrair o usuário via biblioteca JJWT 0.12.
> 3. `JWTAuthenticationFilter`: Intercepta o endpoint `POST /login`, valida a senha com BCrypt e emite o token JWT no cabeçalho e corpo.
> 4. `JWTAuthorizationFilter`: Intercepta cada requisição, valida o cabeçalho `Authorization: Bearer <token>` e injeta o usuário autenticado no contexto do Spring.
> 5. `SecurityConfig`: Configura a filter chain, desabilita CSRF, define sessão STATELESS, libera as rotas públicas e protege as demais."*

### Minuto 1:30 – 2:30 | Demonstração no Postman: Login Válido e Obtenção do Token
> *(No Postman, abra o Teste 1)*
> *"Vamos executar a requisição `POST /login` enviando o JSON com as credenciais do usuário.
> Como podemos ver, a resposta retornou **HTTP 200 OK**.
> No cabeçalho da resposta, temos o header `Authorization: Bearer <token>` e o header de exposição CORS `Access-Control-Expose-Headers`.
> No corpo da resposta, temos o JSON com o token emitido. O Postman capturou esse token automaticamente para utilizarmos nas próximas chamadas."*

### Minuto 2:30 – 3:30 | Acesso a Rota Protegida com o Token
> *(No Postman, abra o Teste 3)*
> *"Agora vamos consultar um recurso protegido do Odysplay: `GET /game/1`.
> Enviamos no cabeçalho `Authorization: Bearer {{jwt_token}}`.
> Ao disparar, o `JWTAuthorizationFilter` validou a assinatura e identificou o usuário. A requisição foi autorizada e obtivemos resposta de sucesso, comprovando que um usuário autenticado acessa os recursos normalmente."*

### Minuto 3:30 – 4:30 | Tentativa de Acesso sem Token e Rejeição de Token Inválido
> *(No Postman, abra o Teste 4 e depois o Teste 5)*
> *"Agora faremos a contraprova:
> Primeiro, no Teste 4, chamamos a mesma rota `GET /game/1` sem enviar o cabeçalho Authorization. Imediatamente o Spring Security bloqueia com **HTTP 401 Unauthorized** e nos retorna um JSON padronizado de erro.
> Em seguida, no Teste 5, enviamos um token adulterado com assinatura violada. O `JWTUtil` identifica a violação e a requisição também é bloqueada com **HTTP 401 Unauthorized**."*

### Minuto 4:30 – 5:30 | Teste de Login Inválido e Conclusão
> *(No Postman, abra o Teste 2)*
> *"Para finalizar os testes de credenciais, no Teste 2 enviamos uma senha incorreta no `POST /login`. Recebemos **HTTP 401 Unauthorized** com a mensagem genérica 'Credenciais inválidas', sem expor detalhes internos do sistema.
> Também implementamos 19 testes automatizados de integração via JUnit 5 e MockMvc, todos aprovados com 100% de sucesso.
> Com isso, demonstramos uma autenticação e autorização stateless, segura e perfeitamente integrada ao Odysplay. Fico à disposição para dúvidas."*

---

## 9. Conclusão da Atividade

A implementação realizada cumpre integralmente todos os critérios de qualidade solicitados:
1. **Compilação e Compatibilidade**: Projeto compila e empacota limpo via Maven (`mvnw.cmd clean verify`).
2. **Integração Real**: Autenticação ligada diretamente à entidade `User` e repositório `UserRepository`.
3. **Criptografia Forte**: Senhas com hash BCrypt e tokens assinados com chave forte de 512 bits via HS256.
4. **Respostas Padronizadas**: Formato uniforme de erro via `ErrorResponse` (HTTP 401 e 403) sem vazamento de dados internos.
5. **CORS e Stateless**: Totalmente preparado para consumo por aplicações frontend web e mobile.
6. **Testes e Coleção**: 19 testes automatizados com JUnit 5 + coleção completa do Postman com scripts automatizados de asserção.
