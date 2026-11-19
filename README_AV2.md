# OdysPlay — Aula 15 / AV2

## Executar localmente
1. Configure o MySQL e confirme `spring.datasource.url`, usuário e senha em `src/main/resources/application.properties`.
2. O projeto tem uma chave JWT padrão apenas para desenvolvimento local. Em produção, configure `JWT_SECRET` como variável de ambiente.
3. No terminal, dentro da pasta do projeto:
   - Windows: `.\mvnw.cmd spring-boot:run`
   - Linux/macOS: `./mvnw spring-boot:run`
4. Acesse `http://localhost:8080/index.html`.

## Frontend
- `index.html`: login por username ou email.
- `signup.html`: cadastro.
- `dashboard.html`: lista notícias e comunidades do usuário autenticado.
- `script.js`: login, armazenamento JWT, fetch autenticado, logout e tratamento de 401/403.
- O dashboard não substitui a autorização do backend; os services filtram os registros do usuário autenticado.

## Postman
Importe:
- `postman/OdysPlay_AV2_Collection.postman_collection.json`
- `postman/OdysPlay_AV2_Environment.postman_environment.json`

Selecione o ambiente `OdysPlay Local`, ajuste o usuário/senha na requisição `Auth > Login - extrair JWT` e execute-a primeiro. O script grava `authorization_token` na collection. As requisições protegidas usam `Bearer {{authorization_token}}`.

A collection contém listagem, criação, consulta, atualização e exclusão de notícias e comunidades, consulta do DTO de usuário sem senha e teste de token inválido. Execute os CRUDs em sequência: os IDs são gravados automaticamente após a criação.

## Observações
- Os endpoints reais utilizados são `/login`, `/user`, `/noticia` e `/comunidade`.
- Usuários comuns têm o `idUsuario` definido pelo backend no momento da criação de notícia/comunidade; não conseguem atribuir o conteúdo a outro usuário.
- A conta ADMIN deve ser configurada no banco ou por bootstrap. O cadastro público sempre cria perfil USER.
- As respostas de listagem de notícias/comunidades usam projections/DTOs de resumo.
