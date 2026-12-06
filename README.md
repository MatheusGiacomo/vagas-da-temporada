# Vagas da Temporada

Projeto Final de **Desenvolvimento Web 2 (CJOWEB2)** do IFSP, Campus Campos do Jordão, com o Prof. Fernando Duarte, em 2026/2.

**Integrantes:** Matheus Di Giacomo e João Pedro Matias Alves de Sousa

## Tema e problema social

**Economia regional.** Em Campos do Jordão, hotéis, restaurantes e lojas contratam muitos trabalhadores temporários na alta temporada. Só que as vagas ficam espalhadas em grupos de WhatsApp e redes sociais, e os moradores, principalmente os jovens que buscam o primeiro emprego, têm dificuldade para encontrá-las. O **Vagas da Temporada** reúne essas vagas em um só lugar, com pesquisa por cargo e segmento.

## Entidades e relacionamento (planejado)

- **Empresa**: nome, CNPJ, segmento, bairro e telefone.
- **Vaga** (entidade principal): cargo, descrição, tipo de contrato, salário, quantidade e data limite.
- `Vaga` → `@ManyToOne` → `Empresa`: uma empresa tem várias vagas e cada vaga pertence a uma empresa. O dono dos dados vem do token JWT.

**Regra de negócio com exceção customizada:** quando a data limite de uma vaga passa, ela fica encerrada e não pode mais ser editada. Uma tentativa de edição lança `VagaEncerradaException`, que o `@ControllerAdvice` trata com status 422 e mensagem em português.

**Tópico de pesquisa:** upload de arquivo, para enviar o logotipo da empresa e exibi-lo na listagem de vagas.

---

## O que já está pronto (aula de 01/12)

### API (`/api`, Spring Boot 3.5 + Java 21)

| Requisito | Onde está |
|---|---|
| Cadastro de usuário com Bean Validation (mensagens em português) | `dto/CadastroRequest`, `AuthController` |
| Login com **JWT** (jjwt, HMAC-SHA256, validade de 2 h) | `security/TokenService`, `service/AuthService` |
| Senha com **BCrypt** | `SecurityConfig.passwordEncoder()`, `UsuarioService` |
| Filtro que lê `Authorization: Bearer` | `security/JwtAuthFilter` |
| `@PreAuthorize` (rota só para ADMIN) | `UsuarioController.listar()` |
| Dono dos dados vindo do token | `@AuthenticationPrincipal` em `/api/usuarios/me` |
| Camada de serviço e `@ControllerAdvice` com erros em JSON | `service/`, `exception/GlobalExceptionHandler` |
| MySQL + migração Flyway | `resources/db/migration/V1__criar_tabela_usuario.sql` |
| CORS liberado para o Angular (`localhost:4200`) | `SecurityConfig.corsConfigurationSource()` |

**Rotas**

| Método | Rota | Acesso | Resposta |
|---|---|---|---|
| POST | `/api/auth/cadastro` | pública | 201 + usuário, 400 (campos inválidos), 409 (e-mail repetido) |
| POST | `/api/auth/login` | pública | 200 + token, 401 (e-mail ou senha incorretos) |
| GET | `/api/usuarios/me` | logado | 200 + dados do usuário do token, 401 sem token |
| GET | `/api/usuarios` | só ADMIN | 200 + lista, 403 para usuário comum |

O arquivo `api/requisicoes.http` tem todas essas requisições prontas para testar no VS Code (extensão REST Client) ou no IntelliJ.

### Front-end (`/web`, Angular 20 + Bootstrap 5)

- **Cadastro**: validação por campo e mensagens da API embaixo do campo certo (ex.: e-mail já cadastrado).
- **Login**: guarda o token no `localStorage`.
- **Interceptor** (`core/auth.interceptor.ts`): envia o token em toda requisição e, se receber 401, desloga e volta para o login.
- **Guardas de rota** (`core/auth.guard.ts`): `/inicio` só abre para quem está logado, e `/login` e `/cadastro` mandam quem já está logado para o início.
- **Barra de navegação**: muda quando o usuário está logado (nome, selo de admin e botão Sair).
- **Início**: mostra nome, e-mail e perfil de quem está logado. O admin também vê a lista de usuários.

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
| `pousada@vagas.com` | `pousada123` | USUARIO |

## Próximos passos

1. Migração `V2` com as tabelas `empresa` e `vaga`, e as entidades com o `@ManyToOne`.
2. CRUD de Vaga (GET/POST/PUT/DELETE com 201/204/404) e pesquisa por cargo e segmento.
3. `VagaEncerradaException` (422) no `GlobalExceptionHandler`.
4. Telas de pesquisa e cadastro de vaga no Angular.
5. Upload do logotipo da empresa (tópico de pesquisa).
