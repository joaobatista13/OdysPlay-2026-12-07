package com.aluno.projetoPro01;

import com.aluno.projetoPro01.models.User;
import com.aluno.projetoPro01.models.Noticia;
import com.aluno.projetoPro01.models.enums.ProfileEnum;
import com.aluno.projetoPro01.repositories.UserRepository;
import com.aluno.projetoPro01.security.JWTUtil;
import com.aluno.projetoPro01.security.UserSpringSecurity;
import com.aluno.projetoPro01.services.NoticiaService;
import com.aluno.projetoPro01.services.UserDetailsServiceImpl;
import com.aluno.projetoPro01.services.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Set;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=test-only-secret-with-at-least-32-bytes")
@AutoConfigureMockMvc
public class SecurityIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserService userService;

    @Autowired
    private NoticiaService noticiaService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private JWTUtil jwtUtil;

    @Test
    @DisplayName("GET /erro retorna 404 no formato padronizado")
    void getUnknownEndpointReturnsNotFoundResponse() throws Exception {
        mockMvc.perform(get("/erro"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Não encontrado"));
    }

    @Test
    @DisplayName("Teste 1: ProfileEnum deve ter valores e códigos corretos")
    void testProfileEnum() {
        assertEquals("ROLE_ADMIN", ProfileEnum.ADMIN.getDescription());
        assertEquals("ROLE_ADMIN", ProfileEnum.ADMIN.getDescricao());
        assertEquals(1, ProfileEnum.ADMIN.getCode());
        assertEquals(1, ProfileEnum.ADMIN.getCodigo());

        assertEquals("ROLE_USER", ProfileEnum.USER.getDescription());
        assertEquals("ROLE_USER", ProfileEnum.USER.getDescricao());
        assertEquals(2, ProfileEnum.USER.getCode());
        assertEquals(2, ProfileEnum.USER.getCodigo());

        assertEquals(ProfileEnum.ADMIN, ProfileEnum.toEnum(1));
        assertEquals(ProfileEnum.USER, ProfileEnum.toEnum(2));
        assertNull(ProfileEnum.toEnum(null));
        assertThrows(IllegalArgumentException.class, () -> ProfileEnum.toEnum(999));
    }

    @Test
    @DisplayName("Teste 2: UserSpringSecurity deve implementar UserDetails e carregar authorities")
    void testUserSpringSecurity() {
        UserSpringSecurity userSecurity = new UserSpringSecurity(
                1L,
                "gamer_admin",
                "$2a$10$encodedHash",
                Set.of(ProfileEnum.ADMIN, ProfileEnum.USER)
        );

        assertEquals(1L, userSecurity.getId());
        assertEquals("gamer_admin", userSecurity.getUsername());
        assertEquals("$2a$10$encodedHash", userSecurity.getPassword());
        assertTrue(userSecurity.isAccountNonExpired());
        assertTrue(userSecurity.isAccountNonLocked());
        assertTrue(userSecurity.isCredentialsNonExpired());
        assertTrue(userSecurity.isEnabled());

        assertTrue(userSecurity.hasRole(ProfileEnum.ADMIN));
        assertTrue(userSecurity.hasRole(ProfileEnum.USER));
        assertEquals(2, userSecurity.getAuthorities().size());
    }

    @Test
    @DisplayName("JWT do administrador deve incluir username e email, mas nunca senha")
    void testAdminTokenClaimsExcludePassword() {
        String passwordHash = "$2a$10$encodedHash";
        UserSpringSecurity admin = new UserSpringSecurity(
                1L, "gamer_admin", "admin@odysplay.com", passwordHash,
                Set.of(ProfileEnum.ADMIN, ProfileEnum.USER));

        String token = jwtUtil.generateToken(admin);
        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(
                        "test-only-secret-with-at-least-32-bytes".getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("gamer_admin", claims.getSubject());
        assertEquals("admin@odysplay.com", claims.get("email", String.class));
        assertNull(claims.get("password"));
        assertFalse(token.contains(passwordHash));
    }

    @Test
    @DisplayName("Teste 3: PasswordEncoder deve criptografar com BCrypt e validar senhas")
    void testPasswordEncoder() {
        String rawPassword = "minhaSenhaSuperSegura123";
        String encoded = passwordEncoder.encode(rawPassword);

        assertNotNull(encoded);
        assertTrue(encoded.startsWith("$2a$") || encoded.startsWith("$2b$"));
        assertTrue(passwordEncoder.matches(rawPassword, encoded));
        assertFalse(passwordEncoder.matches("senhaErrada", encoded));
    }

    @Test
    @DisplayName("Teste 4: Cadastro via UserService deve criptografar senha e associar ROLE_USER")
    void testCreateUserEncryptionAndProfile() {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        User user = new User();
        user.setNome("Testador Odysplay " + uniqueSuffix);
        user.setUsername("testador_" + uniqueSuffix);
        user.setEmail("testador_" + uniqueSuffix + "@odysplay.com");
        user.setPassword("12345678");
        user.setBiografia("Jogador de RPG e Indie Games");
        user.setProfiles(new java.util.HashSet<>(Set.of(ProfileEnum.ADMIN)));

        User saved = userService.create(user);

        assertNotNull(saved.getId());
        assertNotEquals("12345678", saved.getPassword());
        assertTrue(saved.getPassword().startsWith("$2a$"));
        assertTrue(passwordEncoder.matches("12345678", saved.getPassword()));
        assertEquals(Set.of(ProfileEnum.USER), saved.getProfiles());

        // Validar que UserDetailsService carrega o usuário corretamente com authorities
        UserSpringSecurity loaded = (UserSpringSecurity) userDetailsService.loadUserByUsername(saved.getUsername());
        assertEquals(saved.getUsername(), loaded.getUsername());
        assertTrue(loaded.hasRole(ProfileEnum.USER));
    }

    @Test
    @DisplayName("Teste 5: Rota pública POST /user deve permitir cadastro sem autenticação (HTTP 201)")
    void testPublicRegistrationEndpoint() throws Exception {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        String json = String.format("""
                {
                    "nome": "Player Publico %s",
                    "username": "player_%s",
                    "email": "player_%s@odysplay.com",
                    "password": "senhaPlataforma123",
                    "biografia": "Testando rota publica"
                }
                """, uniqueSuffix, uniqueSuffix, uniqueSuffix);

        mockMvc.perform(post("/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"));
    }

    @Test
    @DisplayName("Teste 6: Rota protegida GET /user/{id} deve retornar HTTP 403 Forbidden sem autenticação")
    void testProtectedGetUserEndpoint() throws Exception {
        mockMvc.perform(get("/user/1"))
                .andExpect(result -> {
                    int s = result.getResponse().getStatus();
                    assertTrue(s == 403 || s == 401, "Esperava 403 ou 401, mas obteve: " + s);
                });
    }

    @Test
    @DisplayName("Teste 7: Rota protegida DELETE /user/{id} deve retornar HTTP 403 Forbidden sem autenticação")
    void testProtectedDeleteUserEndpoint() throws Exception {
        mockMvc.perform(delete("/user/1"))
                .andExpect(result -> {
                    int s = result.getResponse().getStatus();
                    assertTrue(s == 403 || s == 401, "Esperava 403 ou 401, mas obteve: " + s);
                });
    }

    @Test
    @DisplayName("Teste 8: Outras rotas da API (ex: GET /dev/1) também devem ser protegidas (HTTP 403/401)")
    void testProtectedOtherEndpoints() throws Exception {
        mockMvc.perform(get("/dev/1"))
                .andExpect(result -> {
                    int s = result.getResponse().getStatus();
                    assertTrue(s == 403 || s == 401, "Esperava 403 ou 401, mas obteve: " + s);
                });
    }

    @Test
    @DisplayName("Teste 9: Validar que UserDetails carrega corretamente o perfil ADMIN e authorities")
    void testAdminUserProfileLoading() throws Exception {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        User adminUser = new User();
        adminUser.setNome("Administrador " + uniqueSuffix);
        adminUser.setUsername("admin_" + uniqueSuffix);
        adminUser.setEmail("admin_" + uniqueSuffix + "@odysplay.com");
        adminUser.setPassword("adminSenhaForte123");
        adminUser.setBiografia("Administrador do Sistema Odysplay");

        User saved = userService.create(adminUser);
        saved.setProfiles(new java.util.HashSet<>(Set.of(ProfileEnum.ADMIN, ProfileEnum.USER)));
        userRepository.save(saved);

        UserSpringSecurity userDetails = (UserSpringSecurity) userDetailsService.loadUserByUsername(saved.getUsername());
        assertNotNull(userDetails);
        assertTrue(userDetails.hasRole(ProfileEnum.ADMIN));
        assertTrue(userDetails.hasRole(ProfileEnum.USER));

        java.util.List<String> authorityStrings = userDetails.getAuthorities().stream()
                .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                .toList();

        assertTrue(authorityStrings.contains("ROLE_ADMIN"));
        assertTrue(authorityStrings.contains("ROLE_USER"));

        mockMvc.perform(get("/user")
                        .header("Authorization", "Bearer " + jwtUtil.generateToken(saved.getUsername())))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Cadastro e atualização não podem conceder perfil ADMIN")
    void testUserCannotGrantAdminProfile() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User user = new User();
        user.setNome("Perfil protegido " + suffix);
        user.setUsername("perfil_" + suffix);
        user.setEmail("perfil_" + suffix + "@odysplay.com");
        user.setPassword("senhaSegura123");
        user.setProfiles(new java.util.HashSet<>(Set.of(ProfileEnum.ADMIN)));

        User created = userService.create(user);
        assertEquals(Set.of(ProfileEnum.USER), created.getProfiles());

        User update = new User();
        update.setId(created.getId());
        update.setProfiles(new java.util.HashSet<>(Set.of(ProfileEnum.ADMIN)));
        UserSpringSecurity principal = (UserSpringSecurity) userDetailsService.loadUserByUsername(created.getUsername());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        principal, null, principal.getAuthorities()));
        try {
            User updated = userService.update(update);
            assertEquals(Set.of(ProfileEnum.USER), updated.getProfiles());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("Usuário autenticado só pode consultar a própria conta")
    void testUserCannotReadAnotherUsersAccount() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User owner = createTestUser("owner_" + suffix);
        User other = createTestUser("other_" + suffix);
        String token = jwtUtil.generateToken(owner.getUsername());

        mockMvc.perform(get("/user/{id}", owner.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/user/{id}", other.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/user/{id}", owner.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profiles\":[\"ADMIN\"]}"))
                .andExpect(status().isNoContent());
        assertEquals(Set.of(ProfileEnum.USER),
                userRepository.findByUsername(owner.getUsername()).orElseThrow().getProfiles());

        mockMvc.perform(put("/user/{id}", other.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"biografia\":\"alteração indevida\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Usuário só pode criar, editar e remover notícias próprias")
    void testUserCanOnlyManageOwnNews() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User owner = createTestUser("news_owner_" + suffix);
        User other = createTestUser("news_other_" + suffix);
        Noticia news = new Noticia();
        news.setIdUsuario(owner.getId());
        news.setTitulo("Notícia " + suffix);
        news.setAutor(owner.getUsername());
        news.setConteudo("Conteúdo de teste");
        news.setCategoria("Teste");
        UserSpringSecurity ownerPrincipal = (UserSpringSecurity) userDetailsService.loadUserByUsername(owner.getUsername());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        ownerPrincipal, null, ownerPrincipal.getAuthorities()));
        Noticia saved;
        try {
            saved = noticiaService.create(news);
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }

        String ownerToken = jwtUtil.generateToken(owner.getUsername());
        String otherToken = jwtUtil.generateToken(other.getUsername());
        String requestBody = """
                {
                    "titulo": "Atualização autorizada"
                }
                """;

        mockMvc.perform(post("/noticia")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "idUsuario": %d,
                                    "titulo": "Notícia criada",
                                    "autor": "%s",
                                    "conteudo": "Conteúdo",
                                    "categoria": "Teste"
                                }
                                """, owner.getId(), owner.getUsername())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/noticia")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "idUsuario": %d,
                                    "titulo": "Notícia forjada",
                                    "autor": "%s",
                                    "conteudo": "Conteúdo",
                                    "categoria": "Teste"
                                }
                                """, other.getId(), other.getUsername())))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/noticia/{id}", saved.getId())
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/noticia/{id}", saved.getId())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/noticia/{id}", saved.getId())
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Usuário comum não pode listar contas ou alterar dados do catálogo")
    void testUserCannotAccessAdminOperations() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User user = createTestUser("regular_" + suffix);
        String token = jwtUtil.generateToken(user.getUsername());

        mockMvc.perform(get("/user")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/game")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Token JWT inválido é rejeitado inclusive em rotas públicas")
    void testInvalidJwtIsRejected() throws Exception {
        mockMvc.perform(get("/")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
    }

    private User createTestUser(String username) {
        User user = new User();
        user.setNome(username);
        user.setUsername(username);
        user.setEmail(username + "@odysplay.com");
        user.setPassword("senhaSegura123");
        return userService.create(user);
    }

    @Test
    @DisplayName("Teste 10: JWTUtil deve gerar token, extrair username e validar com UserDetails")
    void testJWTUtilGenerationAndValidation() {
        String username = "gamer_jwt_test_" + UUID.randomUUID().toString().substring(0, 6);
        UserSpringSecurity userDetails = new UserSpringSecurity(
                99L,
                username,
                "password123",
                Set.of(ProfileEnum.USER)
        );

        String tokenFromUserDetails = jwtUtil.generateToken(userDetails);
        assertNotNull(tokenFromUserDetails);
        assertFalse(tokenFromUserDetails.isBlank());

        String extractedUsername = jwtUtil.getUsernameFromToken(tokenFromUserDetails);
        assertEquals(username, extractedUsername);

        assertTrue(jwtUtil.validateToken(tokenFromUserDetails, userDetails));
        assertTrue(jwtUtil.validateToken(tokenFromUserDetails));

        // Teste de geração por String username direta
        String tokenFromString = jwtUtil.generateToken(username);
        assertEquals(username, jwtUtil.getUsernameFromToken(tokenFromString));
        assertTrue(jwtUtil.validateToken(tokenFromString, userDetails));
    }

    @Test
    @DisplayName("Teste 11: JWTUtil deve rejeitar token adulterado ou usuário incorreto")
    void testJWTUtilRejectsTamperedToken() {
        String username = "usuario_seguro_" + UUID.randomUUID().toString().substring(0, 6);
        UserSpringSecurity userDetails = new UserSpringSecurity(
                100L,
                username,
                "pwd123",
                Set.of(ProfileEnum.USER)
        );

        String token = jwtUtil.generateToken(userDetails);
        String tamperedToken = token.substring(0, token.length() - 5) + "ABCDE";

        assertFalse(jwtUtil.validateToken(tamperedToken));
        assertFalse(jwtUtil.validateToken(tamperedToken, userDetails));
        assertNull(jwtUtil.getUsernameFromToken(tamperedToken));

        // Validar com outro usuário
        UserSpringSecurity otherUser = new UserSpringSecurity(
                101L,
                "outro_usuario",
                "pwd123",
                Set.of(ProfileEnum.USER)
        );
        assertFalse(jwtUtil.validateToken(token, otherUser));
    }

    @Test
    @DisplayName("Teste 12: POST /login com credenciais corretas deve retornar 200 OK + Token no Header e Body")
    void testLoginSuccessWithJwtToken() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User user = new User();
        user.setNome("Odysplay Login Test " + suffix);
        user.setUsername("login_user_" + suffix);
        user.setEmail("login_" + suffix + "@odysplay.com");
        user.setPassword("minhaSenha123");
        user.setBiografia("Testando login com JWT");
        userService.create(user);

        String loginJson = String.format("""
                {
                    "username": "login_user_%s",
                    "password": "minhaSenha123"
                }
                """, suffix);

        MvcResult result = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer token-antigo-invalido")
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(header().exists("Authorization"))
                .andExpect(header().string("Access-Control-Expose-Headers", "Authorization"))
                .andReturn();

        String authHeader = result.getResponse().getHeader("Authorization");
        assertNotNull(authHeader);
        assertTrue(authHeader.startsWith("Bearer "));

        String token = authHeader.substring(7);
        assertEquals("login_user_" + suffix, jwtUtil.getUsernameFromToken(token));

        // Também valida presença no corpo da resposta
        String responseBody = result.getResponse().getContentAsString();
        JsonNode jsonNode = objectMapper.readTree(responseBody);
        assertTrue(jsonNode.has("token"));
        assertEquals(token, jsonNode.get("token").asText());
    }

    @Test
    @DisplayName("Teste 13: POST /login com senha incorreta deve retornar 401 Unauthorized e JSON de erro")
    void testLoginFailureWrongPassword() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User user = new User();
        user.setNome("Odysplay Login Errado " + suffix);
        user.setUsername("user_wrong_pwd_" + suffix);
        user.setEmail("wrong_" + suffix + "@odysplay.com");
        user.setPassword("senhaCorreta123");
        user.setBiografia("Testando senha errada");
        userService.create(user);

        String wrongLoginJson = String.format("""
                {
                    "username": "user_wrong_pwd_%s",
                    "password": "senhaIncorreta999"
                }
                """, suffix);

        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongLoginJson))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Credenciais inválidas"));
    }

    @Test
    @DisplayName("Teste 14: POST /login com usuário inexistente deve retornar 401 Unauthorized")
    void testLoginFailureNonexistentUser() throws Exception {
        String nonexistentLogin = """
                {
                    "username": "usuario_fantasma_inexistente",
                    "password": "qualquerSenha123"
                }
                """;

        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nonexistentLogin))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Credenciais inválidas"));
    }

    @Test
    @DisplayName("Teste 15: Rota protegida GET /user/{id} COM token JWT válido deve retornar 200 OK")
    void testProtectedEndpointWithValidJwtToken() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User user = new User();
        user.setNome("Player Autorizado " + suffix);
        user.setUsername("player_auth_" + suffix);
        user.setEmail("player_auth_" + suffix + "@odysplay.com");
        user.setPassword("playerSenha123");
        user.setBiografia("Acesso autenticado via token");
        User saved = userService.create(user);

        // Fazer login para obter o token
        String loginJson = String.format("""
                {
                    "username": "player_auth_%s",
                    "password": "playerSenha123"
                }
                """, suffix);

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn();

        String token = loginResult.getResponse().getHeader("Authorization");
        assertNotNull(token);

        // Acessar rota protegida com o header Authorization: Bearer <token>
        mockMvc.perform(get("/user/" + saved.getId())
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.username").value(saved.getUsername()))
                .andExpect(jsonPath("$.email").value(saved.getEmail()));
    }

    @Test
    @DisplayName("Teste 16: Rota protegida GET /user/{id} com token inválido deve negar acesso (HTTP 403/401)")
    void testProtectedEndpointWithInvalidJwtToken() throws Exception {
        mockMvc.perform(get("/user/1")
                        .header("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.tokenInvalidoAdulterado"))
                .andExpect(result -> {
                    int s = result.getResponse().getStatus();
                    assertTrue(s == 403 || s == 401, "Esperava 403 ou 401, mas obteve: " + s);
                });
    }

    @Test
    @DisplayName("Teste 17: Fluxo Completo: Cadastro -> Login -> Acesso com Token -> Remoção do Token -> Bloqueio")
    void testFullAuthenticationAndAuthorizationFlow() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);

        // 1. Cadastro via POST /user (Público)
        String registerJson = String.format("""
                {
                    "nome": "Gamer Odysplay %s",
                    "username": "gamer_%s",
                    "email": "gamer_%s@odysplay.com",
                    "password": "odysplayPassword2026",
                    "biografia": "Entusiasta de jogos indie"
                }
                """, suffix, suffix, suffix);

        MvcResult regResult = mockMvc.perform(post("/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andReturn();

        String location = regResult.getResponse().getHeader("Location");
        assertNotNull(location);
        String userIdStr = location.substring(location.lastIndexOf('/') + 1);
        Long userId = Long.parseLong(userIdStr);

        // 2. Login via POST /login -> Recebe Token
        String loginJson = String.format("""
                {
                    "username": "gamer_%s",
                    "password": "odysplayPassword2026"
                }
                """, suffix);

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(header().exists("Authorization"))
                .andReturn();

        String token = loginResult.getResponse().getHeader("Authorization");
        assertNotNull(token);

        // 3. Acessa rota protegida COM Token -> 200 OK
        mockMvc.perform(get("/user/" + userId)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.username").value("gamer_" + suffix));

        // 4. Acessa endpoint protegido específico /user/test-protegido COM Token -> 200 OK
        mockMvc.perform(get("/user/test-protegido")
                        .header("Authorization", token))
                .andExpect(status().isOk());

        // 5. Acessa SEM Token -> Bloqueado (403/401)
        mockMvc.perform(get("/user/" + userId))
                .andExpect(result -> {
                    int s = result.getResponse().getStatus();
                    assertTrue(s == 403 || s == 401, "Sem token deve ser bloqueado com 403 ou 401, mas obteve: " + s);
                });
    }

    @Test
    @DisplayName("Teste 18: Token expirado deve ser rejeitado pelo JWTUtil e bloquear acesso a rotas protegidas (HTTP 401)")
    void testExpiredJwtTokenRejected() throws Exception {
        String username = "gamer_exp_" + UUID.randomUUID().toString().substring(0, 6);
        // Gera token expirado (expirou há 10 segundos)
        String expiredToken = jwtUtil.generateToken(username, -10000L);

        // Validação no JWTUtil
        assertFalse(jwtUtil.validateToken(expiredToken));
        assertNull(jwtUtil.getUsernameFromToken(expiredToken));
        assertTrue(jwtUtil.isTokenExpired(expiredToken));

        // Tentativa de acesso com token expirado na rota protegida -> 401
        mockMvc.perform(get("/user/1")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("Teste 19: Rota de Game (GET /game/1) protegida sem token (401) e acessível com token válido")
    void testGameEndpointSecurity() throws Exception {
        // Sem token -> 401 Unauthorized
        mockMvc.perform(get("/game/1"))
                .andExpect(status().isUnauthorized());

        // Com token válido de um usuário cadastrado no banco
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        User user = new User();
        user.setNome("Gamer Odysplay " + suffix);
        user.setUsername("game_player_" + suffix);
        user.setEmail("game_player_" + suffix + "@odysplay.com");
        user.setPassword("gamePassword123");
        user.setBiografia("Jogador de testes");
        userService.create(user);

        String loginJson = String.format("""
                {
                    "username": "game_player_%s",
                    "password": "gamePassword123"
                }
                """, suffix);

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn();

        String token = loginResult.getResponse().getHeader("Authorization");
        assertNotNull(token);

        mockMvc.perform(get("/game/1")
                        .header("Authorization", token))
                .andExpect(result -> {
                    int s = result.getResponse().getStatus();
                    // Se o jogo com ID 1 não existir no banco de dados, retorna 404 (EntityNotFoundException);
                    // se existir, retorna 200 OK. O essencial é que passou da barreira de autenticação (não é 401 nem 403).
                    assertTrue(s == 200 || s == 404, "Esperava 200 OK ou 404 Not Found, mas obteve status HTTP: " + s);
                });
    }
}
