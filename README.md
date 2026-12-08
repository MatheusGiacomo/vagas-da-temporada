# Vagas da Temporada

Projeto Final de **Desenvolvimento Web 2 (CJOWEB2)** do IFSP, Campus Campos do Jordão, com o Prof. Fernando Duarte, em 2026/2.

**Integrantes:** Matheus Di Giacomo e João Pedro Matias Alves de Sousa

## Tema e problema social

**Economia regional.** Em Campos do Jordão, hotéis, restaurantes e lojas contratam muitos trabalhadores temporários na alta temporada. Só que as vagas ficam espalhadas em grupos de WhatsApp e redes sociais, e os moradores, principalmente os jovens que buscam o primeiro emprego, têm dificuldade para encontrá-las. O **Vagas da Temporada** reúne essas vagas em um só lugar, com pesquisa por cargo e segmento.

## Entidades e relacionamento

- **Usuario**: conta de acesso (e-mail e senha BCrypt) com o perfil `ADMIN`, `CANDIDATO` ou `EMPRESA`.
- **Empresa**: nome, CNPJ, segmento, bairro e telefone. `@OneToOne` com o `Usuario` de perfil EMPRESA.
- **Vaga** (entidade principal): cargo, descrição, tipo de contrato, salário, quantidade e data limite.
- **Candidatura**: o candidato, a vaga, um telefone de contato, uma mensagem opcional e a situação (`EM_ANALISE`, `APROVADA`, `RECUSADA`).
- `Vaga` → `@ManyToOne` → `Empresa`: uma empresa tem várias vagas e cada vaga pertence a uma empresa. O dono dos dados vem do token JWT.
- `Candidatura` → `@ManyToOne` → `Vaga` e → `Usuario`. O par (vaga, candidato) é único no banco: cada pessoa se candidata uma vez a cada vaga.
- **Notificacao**: aviso para um usuário (o sininho da barra de cima), com tipo, texto, link para a página certa e se já foi lido.

**Regra de negócio com exceção customizada:** quando a data limite de uma vaga passa, ela fica encerrada: sai da pesquisa, não pode mais ser editada e não recebe candidaturas. Uma tentativa de edição ou de candidatura lança `VagaEncerradaException`, que o `@ControllerAdvice` trata com status 422 e mensagem em português.

**Tópico de pesquisa:** upload de arquivos. Candidatos e empresas colocam foto de perfil (a logo da empresa aparece na listagem de vagas), e o candidato pode mandar o currículo em PDF ou imagem ao se candidatar.

Como o upload ficou leve:

- **No navegador** (`web/src/app/core/arquivos.ts`), a imagem é redimensionada num `<canvas>` e recomprimida em WebP (JPEG se o navegador não gerar WebP) antes de subir. Uma foto de celular de 4 MB vira um avatar de 256×256 com uns 10 KB. Currículo em imagem fica com no máximo 2000 px no lado maior, legível e bem menor. O PDF vai como está.
- **No servidor** (`ArquivoService`), nada do navegador é aceito sem conferir: o tipo é descoberto pelos primeiros bytes do arquivo (JPEG, PNG, WebP ou PDF; SVG é recusado), as dimensões da imagem são lidas só pelo cabeçalho, sem decodificar a imagem inteira, e o PDF precisa terminar com `%%EOF`. Limites: foto até 512 KB, currículo até 2 MB.
- Os arquivos ficam na tabela `arquivo` (MEDIUMBLOB), separados de `usuario` e `candidatura`, que guardam só o id, então listar vagas nunca carrega bytes. Um arquivo igual a outro do mesmo dono (mesmo SHA-256) não é gravado de novo: quem se candidata a três vagas com o mesmo currículo guarda um arquivo só, e pode reaproveitar o currículo anterior sem reenviar.
- A foto é pública e tem endereço que nunca muda de conteúdo (trocar a foto gera outro id), então vai com `Cache-Control: immutable` de 1 ano e ETag; o navegador baixa uma vez só.
- O currículo é privado: só o candidato e a empresa dona da vaga baixam (`private, no-store`); para os outros a resposta é 404. Currículos que ficaram sem candidatura (desistência, vaga excluída) são apagados na hora, e uma tarefa de hora em hora limpa o que sobrar.

**Notificações** (`NotificacaoService`): a empresa é avisada quando alguém se candidata; o candidato, quando a empresa aprova, recusa ou volta a candidatura para análise, e quando a vaga é excluída. O aviso é gravado na mesma transação da ação, então uma candidatura que falha não gera aviso.

- **Agrupadas:** enquanto não forem lidos, avisos sobre o mesmo assunto viram um só. Dez candidaturas na mesma vaga aparecem como "10 novas candidaturas". Se a empresa clicar em Aprovada e depois em Recusada, o candidato recebe um aviso só, com a decisão final. Se ela voltar para "em análise" antes de o candidato ver, o aviso some.
- **Leves:** o site pergunta só "quantas não lidas" (uma resposta de poucos bytes, consulta coberta por índice), a cada minuto e só com a aba visível. A lista só é buscada quando a pessoa abre o sininho.
- **Lidas sozinhas:** abrir a página para onde o aviso leva (ex.: a lista de candidatos da vaga) marca o aviso como lido.
- Lidas há mais de 30 dias e qualquer uma com mais de 6 meses são apagadas toda madrugada.

**Planilha de candidatos** (`util/Planilha`): a empresa baixa os candidatos de uma vaga em CSV, que abre direto no Excel em português (separador `;`, UTF-8 com BOM para os acentos). Um campo que começa com `=`, `+`, `-` ou `@` ganha um apóstrofo na frente: assim uma mensagem maliciosa de candidato (ex.: `=HYPERLINK(...)`) aparece como texto em vez de virar fórmula quando a empresa abre a planilha (*CSV injection*).

**Documentação da API** (springdoc-openapi): **http://localhost:8080/swagger-ui.html**. Dá para testar todas as rotas pelo navegador: faça login em `POST /api/auth/login`, clique em **Authorize** e cole o token. O perfil exigido por cada rota e as respostas 401/403 são lidos do próprio `@PreAuthorize` (`config/OpenApiConfig`), então a documentação não fica diferente da regra que a API aplica.

---

## O que já está pronto

### API (`/api`, Spring Boot 3.5 + Java 21)

| Requisito | Onde está |
|---|---|
| Cadastro de usuário com Bean Validation (mensagens em português) | `dto/CadastroRequest`, `AuthController` |
| Login com **JWT** (jjwt, HMAC-SHA256, validade de 2 h) | `security/TokenService`, `service/AuthService` |
| Senha com **BCrypt** | `SecurityConfig.passwordEncoder()`, `UsuarioService` |
| Filtro que lê `Authorization: Bearer` | `security/JwtAuthFilter` |
| `@PreAuthorize` por perfil (ADMIN, EMPRESA, CANDIDATO) | `UsuarioController`, `VagaController`, `EmpresaController`, `CandidaturaController` |
| Dono dos dados vindo do token | `@AuthenticationPrincipal` nos controllers; `VagaService.buscarDaEmpresa` confere se a vaga é da empresa logada |
| Camada de serviço e `@ControllerAdvice` com erros em JSON | `service/`, `exception/GlobalExceptionHandler` |
| MySQL + migrações Flyway | `resources/db/migration/V1__...sql` (usuário) e `V2__...sql` (empresa, vaga, candidatura) `V3__...sql` (arquivo) e `V4__...sql` (notificação) |
| Documentação OpenAPI / Swagger UI | `config/OpenApiConfig`, anotações `@Tag`/`@Operation` nos controllers; http://localhost:8080/swagger-ui.html |
| Exceção de regra de negócio (422) | `exception/VagaEncerradaException`, `VagaService.atualizar`, `CandidaturaService.candidatar` |
| CORS liberado para o Angular (`localhost:4200`) | `SecurityConfig.corsConfigurationSource()` |

**Rotas**

| Método | Rota | Acesso | Resposta |
|---|---|---|---|
| POST | `/api/auth/cadastro` | pública | 201 + candidato, 400 (campos inválidos), 409 (e-mail repetido) |
| POST | `/api/auth/cadastro/empresa` | pública | 201 + empresa, 400 (CNPJ/telefone inválidos), 409 (e-mail ou CNPJ repetido) |
| POST | `/api/auth/login` | pública | 200 + token, 401 (e-mail ou senha incorretos), 403 (entrou pela opção errada: candidato x empresa) |
| GET | `/api/usuarios/me` | logado | 200 + dados do usuário do token, 401 sem token |
| PUT | `/api/usuarios/me/foto` | logado | 200 + usuário com `fotoId` (multipart, parte `foto`), 400 tipo/tamanho inválido, 413 grande demais |
| DELETE | `/api/usuarios/me/foto` | logado | 200, remove a foto |
| GET | `/api/arquivos/fotos/{id}` | público | 200 + imagem com cache de 1 ano, 304 com `If-None-Match`, 404 |
| GET | `/api/usuarios` | só ADMIN | 200 + lista, 403 para os outros perfis |
| GET | `/api/vagas?cargo=&segmento=` | pública | 200 + vagas abertas (filtros opcionais), 400 (segmento inválido) |
| GET | `/api/vagas/resumo` | pública | 200 + total de vagas abertas, postos e empresas |
| GET | `/api/vagas/{id}` | pública | 200 ou 404 |
| POST | `/api/vagas` | EMPRESA | 201 + Location, 400 |
| PUT | `/api/vagas/{id}` | EMPRESA dona | 200, 400, 404 (não existe ou é de outra empresa), **422 (vaga encerrada)** |
| DELETE | `/api/vagas/{id}` | EMPRESA dona | 204 (apaga as candidaturas junto), 404 |
| GET | `/api/vagas/{id}/candidaturas` | EMPRESA dona | 200 + candidatos com contato, 404 |
| POST | `/api/vagas/{id}/candidaturas` | CANDIDATO | 201, 400, 404, 409 (já se candidatou), **422 (vaga encerrada)**. JSON, ou multipart com as partes `dados` (JSON) e `curriculo` (PDF/imagem); `curriculoId` no JSON reaproveita um currículo já enviado |
| GET | `/api/vagas/{id}/candidaturas/exportar` | EMPRESA dona | 200 + planilha CSV dos candidatos, 404 |
| GET | `/api/candidaturas/{id}/curriculo` | CANDIDATO dono ou EMPRESA dona da vaga | 200 + arquivo, 404 para os outros |
| GET | `/api/empresas/minha` | EMPRESA | 200 + dados da empresa |
| GET | `/api/empresas/minha/vagas` | EMPRESA | 200 + vagas abertas e encerradas, com o total de candidaturas |
| GET | `/api/candidaturas/minhas` | CANDIDATO | 200 + candidaturas com a vaga |
| PATCH | `/api/candidaturas/{id}/status` | EMPRESA dona | 200 (aprova/recusa), 404 |
| DELETE | `/api/candidaturas/{id}` | CANDIDATO dono | 204 (desiste), 404 |
| GET | `/api/notificacoes` | logado | 200 + as 30 mais recentes |
| GET | `/api/notificacoes/nao-lidas` | logado | 200 + `{ "total": n }` (para o número do sininho) |
| PATCH | `/api/notificacoes/{id}/lida` | logado (dono) | 204, 404 |
| POST | `/api/notificacoes/lidas?link=/rota` | logado | 204; sem `link`, marca todas |

Perfil errado numa rota com `@PreAuthorize` responde 403; sem token, 401. Um registro de outro dono responde 404, para não revelar que ele existe.

Todas as rotas estão documentadas e podem ser testadas no **Swagger UI** (http://localhost:8080/swagger-ui.html). O arquivo `api/requisicoes.http` tem as mesmas requisições prontas para o VS Code (extensão REST Client) ou o IntelliJ.

### Front-end (`/web`, Angular 20 + Bootstrap 5)

- **Página inicial** (pública): busca por cargo e segmento, vagas mais recentes, "como funciona" para candidatos e para empresas e o calendário da temporada.
- **Vagas** (pública): pesquisa com os filtros na URL (`/vagas?cargo=garçom&segmento=GASTRONOMIA`), e o detalhe de cada vaga com o botão de candidatura.
- **Cadastro** de candidato e de empresa (CNPJ conferido também no navegador), com as mensagens da API embaixo do campo certo.
- **Login** com duas opções, "Procuro vaga" e "Sou empresa". Guarda o token no `localStorage` e leva cada perfil para a sua página.
- **Perfil** (`/perfil`): qualquer pessoa logada escolhe a foto (a empresa, a logo), vê a prévia e quanto o arquivo diminuiu antes de salvar, e pode remover.
- **Candidato**: candidata-se pela página da vaga (telefone, mensagem e currículo opcional em PDF ou imagem, com barra de progresso; quem já mandou um currículo pode reaproveitá-lo) e acompanha a situação em **Minhas candidaturas**, onde também pode desistir.
- **Empresa**: em **Minhas vagas** vê as vagas abertas e encerradas e quantas pessoas se candidataram; publica, edita e exclui vagas; abre a lista de candidatos (com foto, currículo para abrir ou baixar e link para WhatsApp e e-mail) e aprova ou recusa cada um. Também baixa a lista de candidatos em planilha (**Exportar planilha**).
- **Notificações**: sininho na barra de cima com o número de avisos não lidos. Cada aviso leva para a página certa (a lista de candidatos da vaga, ou Minhas candidaturas).
- **Admin**: lista de usuários.
- **Interceptor** (`core/auth.interceptor.ts`): envia o token em toda requisição e, se receber 401, desloga e volta para o login.
- **Guardas de rota** (`core/auth.guard.ts`): `perfilGuard` deixa cada área só para o perfil certo (ex.: `/empresa` só para EMPRESA), e `/login` e `/cadastro` mandam quem já está logado para a sua página.
- **Barra de navegação**: visitante vê "Entrar" e "Criar conta"; logado vê os links do seu perfil, o nome e o botão Sair.

### Logs das requisições

Cada requisição para a API aparece no log com o código de resposta:

```
[OK]     GET /api/usuarios/me -> 200 OK (12 ms) usuario=teste@teste.com
[FALHOU] POST /api/auth/login -> 401 Unauthorized (84 ms)
[FALHOU] POST /api/auth/cadastro -> 409 Conflict (20 ms)
```

- **API**: no terminal do `mvn spring-boot:run` ou em `docker compose logs -f api` (`config/LogRequisicoesFilter.java`).
- **Navegador**: F12 > Console, gerado pelo interceptor (`core/auth.interceptor.ts`).

---

## Como executar

### Opção 1: com Docker (mais fácil)

Só precisa do [Docker Desktop](https://www.docker.com/products/docker-desktop/) instalado e aberto. Na pasta do projeto:

```bash
docker compose up --build
```

A primeira vez demora alguns minutos, porque baixa as imagens e as dependências. Quando aparecer `Started VagasTemporadaApplication` no terminal:

| O quê | Endereço |
|---|---|
| Aplicação (Angular) | http://localhost:4200 |
| API | http://localhost:8080/api |
| Documentação da API (Swagger) | http://localhost:8080/swagger-ui.html |
| MySQL (Workbench/DBeaver) | `localhost:3307`, usuário `root`, senha `root` |

O MySQL do Docker usa a porta **3307** para não brigar com um MySQL já instalado no computador.

Comandos úteis:

```bash
docker compose up --build -d     # sobe em segundo plano
docker compose logs -f api       # acompanha o log da API
docker compose down              # para tudo (os dados continuam salvos)
docker compose down -v           # para tudo e APAGA o banco (volta aos usuários de teste)
```

Depois de mudar o código, rode `docker compose up --build` de novo para reconstruir.

### Opção 2: sem Docker (para desenvolver)

#### Pré-requisitos

- Java 21 e Maven (ou só a IDE: IntelliJ, VS Code ou Eclipse)
- MySQL 8 rodando em `localhost:3306`
- Node.js 20.19 ou mais recente (ou 22.12+) e npm

#### 1. API

```bash
cd api
mvn spring-boot:run
```

O banco `vagas_temporada` é criado sozinho. Por padrão a API usa o usuário `root` com a senha `root`. Se o seu MySQL usa outra senha, troque em `src/main/resources/application.properties` ou defina as variáveis de ambiente:

```bash
# Linux/Mac
DB_USER=root DB_PASSWORD=suasenha mvn spring-boot:run
# Windows (PowerShell)
$env:DB_PASSWORD="suasenha"; mvn spring-boot:run
```

A API sobe em `http://localhost:8080`.

#### 2. Front-end

```bash
cd web
npm install
npm start
```

O navegador abre em `http://localhost:4200`.

## Usuários de teste

Eles são criados automaticamente na primeira vez que a API sobe (`config/DadosIniciais.java`):

| E-mail | Senha | Perfil |
|---|---|---|
| `admin@vagas.com` | `admin123` | ADMIN (vê a lista de usuários) |
| `candidato@vagas.com` | `candidato123` | CANDIDATO (já tem uma candidatura) |
| `pousada@vagas.com` | `pousada123` | EMPRESA: Pousada Vale Verde (tem uma vaga encerrada, para testar o 422) |
| `restaurante@vagas.com` | `restaurante123` | EMPRESA: Fondue da Serra |
| `chocolataria@vagas.com` | `chocolate123` | EMPRESA: Chocolates Araucária |

As vagas de exemplo são criadas com datas limite contadas a partir do dia em que a API sobe pela primeira vez. Para recriar tudo do zero: `docker compose down -v`.

## Próximos passos

1. Tela para a empresa editar os próprios dados.
