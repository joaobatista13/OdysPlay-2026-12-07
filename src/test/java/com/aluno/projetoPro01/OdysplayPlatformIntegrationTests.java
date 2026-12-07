package com.aluno.projetoPro01;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "jwt.secret=test-only-secret-with-at-least-32-bytes")
@AutoConfigureMockMvc
public class OdysplayPlatformIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Cadastro dos três tipos (Gamer, Dev, Empresa), login com seleção de perfil e troca de perfil")
    void testThreeProfilesRegistrationLoginAndSwitch() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);

        // 1. Cadastro Gamer
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "USER",
                                    "nome": "Gamer %s",
                                    "username": "gamer_%s",
                                    "email": "gamer_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "biografia": "Jogador de RPG"
                                }
                                """, s, s, s)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activeProfile").value("USER"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Gamer não pode logar como DEV se não tem perfil Dev
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "username": "gamer_%s",
                                    "password": "senhaForte123",
                                    "profile": "DEV"
                                }
                                """, s)))
                .andExpect(status().isForbidden());

        // 2. Cadastro Dev
        MvcResult devReg = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "DEV",
                                    "nome": "Dev %s",
                                    "username": "dev_%s",
                                    "email": "dev_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "especialidade": "Unity / C#",
                                    "dataNascimento": "1998-04-15",
                                    "githubUrl": "https://github.com/dev_%s"
                                }
                                """, s, s, s, s)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activeProfile").value("DEV"))
                .andExpect(jsonPath("$.dev.especialidade").value("Unity / C#"))
                .andReturn();

        String devToken = objectMapper.readTree(devReg.getResponse().getContentAsString()).get("token").asText();

        // Dev pode alternar para USER (Gamer), e depois volta para DEV; não pode alternar para EMPRESA
        MvcResult switchToUser = mockMvc.perform(post("/auth/switch-profile")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profile\":\"USER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProfile").value("USER"))
                .andReturn();

        String gamerScopedToken = objectMapper.readTree(switchToUser.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(post("/auth/switch-profile")
                        .header("Authorization", "Bearer " + gamerScopedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profile\":\"EMPRESA\"}"))
                .andExpect(status().isForbidden());

        // Enquanto está com perfil USER ativo, não pode divulgar projeto de Dev
        mockMvc.perform(post("/projeto")
                        .header("Authorization", "Bearer " + gamerScopedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeJogo\":\"Jogo X\",\"sinopse\":\"Sinopse\",\"generos\":\"RPG\"}"))
                .andExpect(status().isForbidden());

        // Volta para DEV e divulga projeto com sucesso
        mockMvc.perform(post("/projeto")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeJogo\":\"Jogo X\",\"sinopse\":\"RPG Tático\",\"generos\":\"RPG\",\"tags\":\"#indie\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeJogo").value("Jogo X"));

        // 3. Cadastro Empresa
        String cnpj = String.format("12.345.%03d/0001-99", Math.abs(s.hashCode()) % 900 + 100);
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "EMPRESA",
                                    "nome": "Resp %s",
                                    "username": "emp_%s",
                                    "email": "emp_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "nomeEmpresa": "Studio %s",
                                    "cnpj": "%s",
                                    "setor": "Indie Games"
                                }
                                """, s, s, s, s, cnpj)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activeProfile").value("EMPRESA"))
                .andExpect(jsonPath("$.empresa.nomeEmpresa").value("Studio " + s));
    }

    @Test
    @DisplayName("Fluxo completo: Publicações, Curtidas/Favoritos, Comentários, Comunidades e Notificações")
    void testSocialPostsLikesFavoritesCommentsCommunitiesAndNotifications() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);

        MvcResult u1Reg = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "USER",
                                    "nome": "Autor %s",
                                    "username": "autor_%s",
                                    "email": "autor_%s@odysplay.com",
                                    "password": "senhaForte123"
                                }
                                """, s, s, s)))
                .andExpect(status().isCreated())
                .andReturn();
        String u1Token = objectMapper.readTree(u1Reg.getResponse().getContentAsString()).get("token").asText();

        MvcResult u2Reg = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "USER",
                                    "nome": "Leitor %s",
                                    "username": "leitor_%s",
                                    "email": "leitor_%s@odysplay.com",
                                    "password": "senhaForte123"
                                }
                                """, s, s, s)))
                .andExpect(status().isCreated())
                .andReturn();
        String u2Token = objectMapper.readTree(u2Reg.getResponse().getContentAsString()).get("token").asText();

        // Criar comunidade
        MvcResult comRes = mockMvc.perform(post("/comunidade")
                        .header("Authorization", "Bearer " + u1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "nome": "Comunidade %s",
                                    "descricao": "Discussões sobre jogos",
                                    "regras": "Respeito",
                                    "topicoPrincipal": "RPG"
                                }
                                """, s)))
                .andExpect(status().isCreated())
                .andReturn();
        long comId = objectMapper.readTree(comRes.getResponse().getContentAsString()).get("id").asLong();

        // u2 entra na comunidade
        mockMvc.perform(post("/comunidade/{id}/entrar", comId)
                        .header("Authorization", "Bearer " + u2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.membro").value(true));

        // Criar publicação dentro da comunidade
        MvcResult postRes = mockMvc.perform(post("/noticia")
                        .header("Authorization", "Bearer " + u1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "titulo": "Lançamento Indie %s",
                                    "conteudo": "Confira nosso novo jogo!",
                                    "categoria": "LANCAMENTOS",
                                    "idComunidade": %d
                                }
                                """, s, comId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idComunidade").value(comId))
                .andReturn();
        long postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("id").asLong();

        // u2 curte e comenta
        mockMvc.perform(post("/noticia/{id}/curtir", postId)
                        .header("Authorization", "Bearer " + u2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curtidaPeloUsuario").value(true))
                .andExpect(jsonPath("$.likesCount").value(1));

        // Favoritos de u2 contém o post curtido
        mockMvc.perform(get("/noticia/favoritos")
                        .header("Authorization", "Bearer " + u2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(postId));

        // u2 comenta
        mockMvc.perform(post("/noticia/{id}/comentarios", postId)
                        .header("Authorization", "Bearer " + u2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conteudo\":\"Excelente notícia!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conteudo").value("Excelente notícia!"));

        // u1 recebeu notificações (boas-vindas, comunidade, novo membro, curtida, comentário)
        MvcResult notifRes = mockMvc.perform(get("/notificacao")
                        .header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidasCount").isNumber())
                .andReturn();
        JsonNode notifJson = objectMapper.readTree(notifRes.getResponse().getContentAsString());
        assertTrue(notifJson.get("naoLidasCount").asLong() >= 3);

        mockMvc.perform(patch("/notificacao/ler-todas")
                        .header("Authorization", "Bearer " + u1Token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Game Jams e Ofertas de Emprego respeitam permissões exclusivas de Empresa e Dev")
    void testGameJamsAndJobOffersPermissions() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);
        String cnpj = String.format("45.678.%03d/0001-10", Math.abs(s.hashCode()) % 900 + 100);

        // Registrar Empresa, Dev e Gamer
        String empToken = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "EMPRESA",
                                    "nome": "Gestor %s",
                                    "username": "gestor_%s",
                                    "email": "gestor_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "nomeEmpresa": "Estudio %s",
                                    "cnpj": "%s",
                                    "setor": "Jogos"
                                }
                                """, s, s, s, s, cnpj)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("token").asText();

        String devToken = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "DEV",
                                    "nome": "DevJam %s",
                                    "username": "devjam_%s",
                                    "email": "devjam_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "especialidade": "Godot",
                                    "dataNascimento": "1999-09-09"
                                }
                                """, s, s, s)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("token").asText();

        String gamerToken = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "USER",
                                    "nome": "Gamer %s",
                                    "username": "gm_%s",
                                    "email": "gm_%s@odysplay.com",
                                    "password": "senhaForte123"
                                }
                                """, s, s, s)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("token").asText();

        // Empresa cria Game Jam
        MvcResult jamRes = mockMvc.perform(post("/game")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "nomeGameJam": "Jam %s",
                                    "tema": "Cyberpunk",
                                    "regras": "Originalidade",
                                    "descricaoGameJam": "48 horas",
                                    "premios": "R$ 3000"
                                }
                                """, s)))
                .andExpect(status().isCreated())
                .andReturn();
        long jamId = objectMapper.readTree(jamRes.getResponse().getContentAsString()).get("id").asLong();

        // Gamer NÃO pode se inscrever em Game Jam (403)
        mockMvc.perform(post("/game/{id}/inscrever", jamId)
                        .header("Authorization", "Bearer " + gamerToken))
                .andExpect(status().isForbidden());

        // Dev pode se inscrever, e duplicidade retorna 409 Conflict
        mockMvc.perform(post("/game/{id}/inscrever", jamId)
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeProjeto\":\"NeonRunner\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/game/{id}/inscrever", jamId)
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeProjeto\":\"NeonRunner\"}"))
                .andExpect(status().isConflict());

        // Empresa cria Oferta de Emprego (Dev/Gamer bloqueados)
        mockMvc.perform(post("/oferta")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Dev\",\"descricao\":\"Desc\",\"tipoContrato\":\"PJ\",\"modalidade\":\"Remoto\",\"nivel\":\"Pleno\"}"))
                .andExpect(status().isForbidden());

        MvcResult ofertaRes = mockMvc.perform(post("/oferta")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Dev Godot\",\"descricao\":\"Jogo 2D\",\"tipoContrato\":\"PJ\",\"modalidade\":\"Remoto\",\"nivel\":\"Pleno\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long ofertaId = objectMapper.readTree(ofertaRes.getResponse().getContentAsString()).get("id").asLong();

        // Gamer não pode candidatar; Dev pode e duplicidade retorna 409
        mockMvc.perform(post("/oferta/{id}/candidatar", ofertaId)
                        .header("Authorization", "Bearer " + gamerToken))
                .andExpect(status().isForbidden());

        MvcResult candRes = mockMvc.perform(post("/oferta/{id}/candidatar", ofertaId)
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mensagem\":\"Tenho experiência com Godot\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ENVIADA"))
                .andReturn();
        long candId = objectMapper.readTree(candRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/oferta/{id}/candidatar", ofertaId)
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isConflict());

        // Empresa atualiza status da candidatura
        mockMvc.perform(patch("/oferta/candidatura/{id}/status", candId)
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACEITA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEITA"));
    }

    @Test
    @DisplayName("Validações de campos obrigatórios, e-mail, senha, CNPJ, status Dev e prevenção de duplicidade")
    void testValidationAndDuplicatePrevention() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);

        // E-mail inválido e senha curta -> 400
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tipoPerfil": "USER",
                                    "nome": "Invalido",
                                    "username": "inv_user",
                                    "email": "email_sem_arroba",
                                    "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Dev com data de nascimento futura -> 400
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "DEV",
                                    "nome": "Dev Futuro",
                                    "username": "devfut_%s",
                                    "email": "devfut_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "especialidade": "Unity",
                                    "dataNascimento": "2099-01-01"
                                }
                                """, s, s)))
                .andExpect(status().isBadRequest());

        // Dev com status inválido -> 400
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "DEV",
                                    "nome": "Dev Status Inv",
                                    "username": "devst_%s",
                                    "email": "devst_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "especialidade": "Unity",
                                    "dataNascimento": "1999-01-01",
                                    "status": "INVALIDO"
                                }
                                """, s, s)))
                .andExpect(status().isBadRequest());

        // Empresa com CNPJ inválido -> 400
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "EMPRESA",
                                    "nome": "Emp Inv",
                                    "username": "empinv_%s",
                                    "email": "empinv_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "nomeEmpresa": "Studio Inv",
                                    "cnpj": "00.000.000/0000-00",
                                    "setor": "Jogos"
                                }
                                """, s, s)))
                .andExpect(status().isBadRequest());

        // Cadastro válido e tentativa de duplicidade -> 409 Conflict
        String cnpj = String.format("55.123.%03d/0001-44", Math.abs(s.hashCode()) % 900 + 100);
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "EMPRESA",
                                    "nome": "Emp Valida",
                                    "username": "empok_%s",
                                    "email": "empok_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "nomeEmpresa": "Studio Valido %s",
                                    "cnpj": "%s",
                                    "setor": "Jogos"
                                }
                                """, s, s, s, cnpj)))
                .andExpect(status().isCreated());

        // Mesmo username -> 409
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "USER",
                                    "nome": "Dup",
                                    "username": "empok_%s",
                                    "email": "outro_%s@odysplay.com",
                                    "password": "senhaForte123"
                                }
                                """, s, s)))
                .andExpect(status().isConflict());

        // Mesmo CNPJ -> 409
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                    "tipoPerfil": "EMPRESA",
                                    "nome": "Emp Dup",
                                    "username": "empdup_%s",
                                    "email": "empdup_%s@odysplay.com",
                                    "password": "senhaForte123",
                                    "nomeEmpresa": "Outra Studio",
                                    "cnpj": "%s",
                                    "setor": "Jogos"
                                }
                                """, s, s, cnpj)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Segurança e matriz de autorização cruzada entre perfis e contas")
    void testCrossAccountSecurityAndRoleMatrix() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);
        String cnpjA = String.format("71.111.%03d/0001-11", Math.abs(s.hashCode()) % 900 + 100);
        String cnpjB = String.format("72.222.%03d/0001-22", Math.abs(s.hashCode()) % 900 + 100);

        // Sem token -> 401
        mockMvc.perform(get("/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/noticia")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/notificacao")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/oferta")).andExpect(status().isUnauthorized());

        JsonNode empA = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"tipoPerfil":"EMPRESA","nome":"EmpA %s","username":"empa_%s","email":"empa_%s@odysplay.com","password":"senhaForte123","nomeEmpresa":"Studio A %s","cnpj":"%s","setor":"Jogos"}
                                """, s, s, s, s, cnpjA)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String empAToken = empA.get("token").asText();

        JsonNode empB = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"tipoPerfil":"EMPRESA","nome":"EmpB %s","username":"empb_%s","email":"empb_%s@odysplay.com","password":"senhaForte123","nomeEmpresa":"Studio B %s","cnpj":"%s","setor":"Jogos"}
                                """, s, s, s, s, cnpjB)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String empBToken = empB.get("token").asText();

        JsonNode devA = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"tipoPerfil":"DEV","nome":"DevA %s","username":"deva_%s","email":"deva_%s@odysplay.com","password":"senhaForte123","especialidade":"C#","dataNascimento":"1996-03-10"}
                                """, s, s, s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String devAToken = devA.get("token").asText();

        JsonNode gamerA = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"tipoPerfil":"USER","nome":"GamerA %s","username":"gamera_%s","email":"gamera_%s@odysplay.com","password":"senhaForte123"}
                                """, s, s, s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String gamerAToken = gamerA.get("token").asText();

        // Empresa A cria Game Jam e Vaga
        long jamId = objectMapper.readTree(mockMvc.perform(post("/game")
                        .header("Authorization", "Bearer " + empAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"nomeGameJam\":\"JamSec %s\",\"tema\":\"Sci-Fi\",\"regras\":\"Regras\",\"descricaoGameJam\":\"Desc\"}", s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        long ofertaId = objectMapper.readTree(mockMvc.perform(post("/oferta")
                        .header("Authorization", "Bearer " + empAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Unity Dev\",\"descricao\":\"Desc\",\"tipoContrato\":\"CLT\",\"modalidade\":\"Remoto\",\"nivel\":\"Pleno\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Dev se candidata
        long candId = objectMapper.readTree(mockMvc.perform(post("/oferta/{id}/candidatar", ofertaId)
                        .header("Authorization", "Bearer " + devAToken))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Empresa tentando funções exclusivas de Dev -> 403 (inclusive sem Content-Type application/json)
        mockMvc.perform(post("/projeto")
                        .header("Authorization", "Bearer " + empAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeJogo\":\"X\",\"sinopse\":\"S\",\"generos\":\"RPG\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/game/{id}/inscrever", jamId)
                        .header("Authorization", "Bearer " + empAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/oferta/{id}/candidatar", ofertaId)
                        .header("Authorization", "Bearer " + empAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/oferta/{id}/candidatar", ofertaId)
                        .header("Authorization", "Bearer " + empAToken)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/oferta/{id}/candidatar", ofertaId)
                        .header("Authorization", "Bearer " + devAToken)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isUnsupportedMediaType());

        // Empresa B não pode editar/excluir Game Jam nem Oferta nem gerenciar candidaturas da Empresa A -> 403
        mockMvc.perform(put("/game/{id}", jamId)
                        .header("Authorization", "Bearer " + empBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tema\":\"Hack\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/game/{id}", jamId)
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/oferta/{id}/candidaturas", ofertaId)
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/oferta/candidatura/{id}/status", candId)
                        .header("Authorization", "Bearer " + empBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACEITA\"}"))
                .andExpect(status().isForbidden());

        // Gamer não pode acessar notificação de outra conta nem excluir conta alheia -> 403
        long empNotifId = objectMapper.readTree(mockMvc.perform(get("/notificacao")
                        .header("Authorization", "Bearer " + empAToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("notificacoes").get(0).get("id").asLong();
        mockMvc.perform(patch("/notificacao/{id}/lida", empNotifId)
                        .header("Authorization", "Bearer " + gamerAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/user/{id}", empA.get("user").get("id").asLong())
                        .header("Authorization", "Bearer " + gamerAToken))
                .andExpect(status().isForbidden());

        // Recursos inexistentes -> 404
        mockMvc.perform(get("/noticia/999999").header("Authorization", "Bearer " + gamerAToken)).andExpect(status().isNotFound());
        mockMvc.perform(get("/comunidade/999999").header("Authorization", "Bearer " + gamerAToken)).andExpect(status().isNotFound());
        mockMvc.perform(get("/game/999999").header("Authorization", "Bearer " + gamerAToken)).andExpect(status().isNotFound());
        mockMvc.perform(get("/oferta/999999").header("Authorization", "Bearer " + gamerAToken)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Separação notícias/posts, recomendações, remoção de favoritos, limites de Game Jam, perfil público e exclusão íntegra")
    void testRecommendationsFavoritesLimitsPublicProfileAndDeleteIntegrity() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);
        String cnpj = String.format("88.333.%03d/0001-55", Math.abs(s.hashCode()) % 900 + 100);

        JsonNode emp = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"tipoPerfil":"EMPRESA","nome":"EmpF %s","username":"empf_%s","email":"empf_%s@odysplay.com","password":"senhaForte123","nomeEmpresa":"Studio F %s","cnpj":"%s","setor":"Indie"}
                                """, s, s, s, s, cnpj)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String empToken = emp.get("token").asText();

        JsonNode dev1 = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"tipoPerfil":"DEV","nome":"Dev1 %s","username":"dev1f_%s","email":"dev1f_%s@odysplay.com","password":"senhaForte123","especialidade":"Godot","dataNascimento":"1997-05-05"}
                                """, s, s, s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String dev1Token = dev1.get("token").asText();
        long dev1UserId = dev1.get("user").get("id").asLong();

        JsonNode dev2 = objectMapper.readTree(mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"tipoPerfil":"DEV","nome":"Dev2 %s","username":"dev2f_%s","email":"dev2f_%s@odysplay.com","password":"senhaForte123","especialidade":"Unreal","dataNascimento":"1998-06-06"}
                                """, s, s, s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String dev2Token = dev2.get("token").asText();

        // Criar comunidade, entrar, editar e publicar
        long comId = objectMapper.readTree(mockMvc.perform(post("/comunidade")
                        .header("Authorization", "Bearer " + dev1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"nome\":\"ComGodot %s\",\"descricao\":\"Desc\",\"topicoPrincipal\":\"Godot\"}", s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/comunidade/{id}", comId)
                        .header("Authorization", "Bearer " + dev1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topicoPrincipal\":\"Godot 4\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/comunidade/{id}/entrar", comId)
                        .header("Authorization", "Bearer " + dev2Token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/comunidade/{id}/membros", comId)
                        .header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Postagem vs Notícia
        long postId = objectMapper.readTree(mockMvc.perform(post("/noticia")
                        .header("Authorization", "Bearer " + dev1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"titulo\":\"Post Godot %s\",\"conteudo\":\"Dica de Godot\",\"categoria\":\"POSTAGEM\",\"idComunidade\":%d}", s, comId)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        long newsId = objectMapper.readTree(mockMvc.perform(post("/noticia")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"titulo\":\"Noticia %s\",\"conteudo\":\"Grande lançamento\",\"categoria\":\"LANCAMENTOS\"}", s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/noticia?categoria=NOTICIAS")
                        .header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + postId + ")]").isEmpty())
                .andExpect(jsonPath("$[?(@.id == " + newsId + ")]").isNotEmpty());

        // Curtir e descurtir (Favoritos)
        mockMvc.perform(post("/noticia/{id}/curtir", postId).header("Authorization", "Bearer " + dev2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curtidaPeloUsuario").value(true));
        mockMvc.perform(post("/noticia/{id}/curtir", postId).header("Authorization", "Bearer " + dev2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curtidaPeloUsuario").value(false));
        mockMvc.perform(get("/noticia/favoritos").header("Authorization", "Bearer " + dev2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + postId + ")]").isEmpty());

        // Comentário e exclusão por autor
        long commentId = objectMapper.readTree(mockMvc.perform(post("/noticia/{id}/comentarios", postId)
                        .header("Authorization", "Bearer " + dev2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conteudo\":\"Bom post!\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(delete("/noticia/{nid}/comentarios/{cid}", postId, commentId)
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/noticia/{nid}/comentarios/{cid}", postId, commentId)
                        .header("Authorization", "Bearer " + dev2Token))
                .andExpect(status().isNoContent());

        // Recomendações
        mockMvc.perform(get("/noticia/recomendados").header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // Game Jam com limite maxParticipantes = 1 e organizadores
        long jamId = objectMapper.readTree(mockMvc.perform(post("/game")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"nomeGameJam":"JamLim %s","tema":"Pixel","regras":"R","descricaoGameJam":"D","maxParticipantes":1,"dataLimiteInscricao":"2027-12-01","dataResultado":"2027-12-10"}
                                """, s)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/game/{id}/organizadores", jamId).header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empresa.nomeEmpresa").value("Studio F " + s));

        mockMvc.perform(post("/game/{id}/inscrever", jamId).header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/game/{id}/inscrever", jamId).header("Authorization", "Bearer " + dev2Token))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/game/{id}/inscrever", jamId).header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isNoContent());

        // Perfil público não expõe e-mail nem senha
        mockMvc.perform(get("/perfil/{id}", dev1UserId).header("Authorization", "Bearer " + dev2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("dev1f_" + s))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());

        // Exclusão de comunidade mantém post com idComunidade = null
        mockMvc.perform(delete("/comunidade/{id}", comId).header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/noticia/{id}", postId).header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idComunidade").isEmpty());

        // Exclusão completa de usuário Dev com posts/likes/notificações sem erro de FK -> 204
        mockMvc.perform(delete("/user/{id}", dev1UserId).header("Authorization", "Bearer " + dev1Token))
                .andExpect(status().isNoContent());
    }
}
