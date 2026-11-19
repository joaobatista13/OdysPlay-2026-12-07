# OdysPlay — atualização Aula 14

## O que foi implementado
- `AuthorizationException` com resposta HTTP 403 e mensagem `Acesso negado!`.
- `UserService.authenticated()` obtém o usuário autenticado pelo `SecurityContextHolder`.
- `UserService.validateOwnerOrAdmin()` centraliza a regra ADMIN ou proprietário.
- `NoticiaService` e `ComunidadeService` verificam propriedade em leitura por ID, atualização e exclusão.
- Listagens desses recursos são filtradas pelo usuário; ADMIN consulta todos.
- Criação por usuário comum ignora `idUsuario` enviado no corpo e associa o registro ao usuário do token. ADMIN pode informar `idUsuario`.
- DTOs de criação, atualização e resposta para notícias e comunidades; DTO de resposta para usuário sem senha/perfis.
- Projections `NoticiaSummary` e `ComunidadeSummary` usadas nas listagens para selecionar campos resumidos.

## Teste no Postman
1. Cadastre dois usuários A e B e faça login com cada um para obter os JWTs.
2. Com token A, crie uma notícia e uma comunidade (POST `/noticias` e `/comunidades`). O backend associa os registros ao usuário A.
3. Com token A, consulte `GET /noticias/{idA}`: deve retornar 200.
4. Com token B, consulte `GET /noticias/{idA}`: deve retornar 403 e `message: Acesso negado!`. Repita para comunidades.
5. Com token B, tente PUT e DELETE nos IDs de A: devem retornar 403.
6. Faça login como ADMIN e consulte os mesmos IDs: deve retornar 200.
7. Confira que `GET /users/{id}` e respostas de criação não incluem `password` nem `profiles`.

## JSON de criação
`POST /noticias`:
```json
{ "titulo": "Minha notícia", "autor": "Autor", "conteudo": "Conteúdo", "categoria": "Jogos" }
```
`POST /comunidades`:
```json
{ "nome": "Comunidade Gamer", "regras": "Respeito", "descricao": "Comunidade para jogadores", "topicoPrincipal": "Jogos" }
```
Para ADMIN, acrescente `"idUsuario": 2` para escolher o proprietário. Para usuário comum esse campo é ignorado.

## Observações
- Os endpoints de notícias e comunidades agora retornam DTOs, não entidades JPA completas. As listagens usam projections resumidas.
- As demais rotas administrativas de `Game`, `Dev` e `Empresa` continuam protegidas pela configuração de segurança já existente.
- Configure seu MySQL em `src/main/resources/application.properties` e use JDK 25, conforme `pom.xml`. O ambiente de execução desta preparação tinha JDK 21 e não permitiu executar o Maven Wrapper; portanto, valide a compilação no ambiente configurado do projeto antes da apresentação.
