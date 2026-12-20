# 🛠️ Assistência Técnica

Sistema web para gerenciamento de uma assistência técnica, desenvolvido para facilitar o controle de clientes, aparelhos, serviços, ordens de serviço, técnicos e agendamentos.

O sistema permite registrar clientes e dispositivos, abrir ordens de serviço, acompanhar o andamento da manutenção enotificar os clientes por e-mail sobre mudanças de status em tempo real.

## 💻 Tecnologias

| Camada | Tecnologias |
|---|---|
| **Backend** | Java 21, Spring Boot 4.1, Spring Web, Spring Data JPA (Hibernate), Spring Security (OAuth2), Spring Kafka, Spring Data Redis / Spring Cache, Spring Mail, Lombok |
| **Frontend** | Angular (TypeScript, HTML5 e SCSS/CSS) |
| **Banco de Dados e Migração:** | PostgreSQL 16 e Flyway |
| **Cache** | Redis 7 |
| **Mensageria:** | Apache Kafka (modo KRaft) |
| **Autenticação** | JWT assinado com chaves RSA (RS256) e senhas com BCrypt |
| **Ferramentas:** | Maven, Docker, Docker Compose e Git/GitHub |

## Sobre o sistema

- **CRUD:** Gestão de clientes, técnicos, aparelhos, serviços, ordens de serviço (OS) e usuários através da interface web.
- **Itens da ordem:** serviços adicionados a cada OS, com quantidade e preço unitário. O total é calculado automaticamente.
- **Autenticação com JWT:** login por e-mail e senha. O token carrega o perfil do usuário (**Admin** ou **Técnico**) e é enviado em todas as chamadas ao backend.
- **Eventos com Kafka:** a cada mudança de situação de uma OS, o backend publica um evento.
- **Notificações por E-mail:** Envio automático de e-mails via SMTP Gmail para informar o cliente sobre a abertura, atualização e conclusão das ordens de serviço.
- **Cache com Redis:** a consulta de ordens (por id e a listagem) é guardada em cache para reduzir idas ao banco.
- **Versionamento do Banco de Dados:** Migrações gerenciadas pelo Flyway.
- **Infraestrutura Containerizada:** PostgreSQL, Kafka, Redis, backend e frontend via Docker Compose.


### Regras de negócio principais

- A OS só pode ser atribuída a um **técnico ativo**, e só pode ser aberta com um aparelho existente.
- Itens só podem ser adicionados, alterados ou removidos enquanto a OS estiver **Aberta**.
- Só é possível usar **serviços ativos** nos itens.
- Uma OS só pode ser excluída se estiver **Aberta** e sem itens.
- Não é possível excluir um **cliente** que possui aparelhos, nem um **técnico** que possui ordens.

## 🔄 Como Funciona o Fluxo

O sistema organiza o processo de atendimento da assistência técnica, desde o cadastro do cliente e de seu aparelho até a finalização do serviço.

### 1. Cadastro e gerenciamento

- **Cliente:** Registro das informações dos clientes.
- **Aparelho:** Cadastro de computadores e celulares vinculados a um cliente (tipo, marca, modelo, número de série e observações).
- **Técnico:** Cadastro dos profissionais responsáveis pelos atendimentos.
- **Serviços:** Cadastro dos serviços oferecidos pela assistência técnica, com seus respectivos preços.
- **Usuário:** quem acessa o sistema (nome, e-mail, senha e perfil).

### 2. Abertura da ordem de serviço

Com os dados cadastrados, é possível abrir uma ordem de serviço.

- Seleciona-se o aparelho que será atendido e o técnico responsável.
- Registra-se o defeito relatado pelo cliente.
- A ordem recebe automaticamente a situação **Aberta** e a data de abertura.

### 3. Composição da ordem de serviço

Enquanto a ordem estiver aberta, podem ser adicionados os serviços que serão realizados. Cada item possui o serviço selecionado, a quantidade e o preço unitário (se não for informado, usa o preço padrão do serviço). O sistema calcula o **subtotal** de cada item e o **total** da ordem.

### 4. Situações da ordem

- **Aberta:** ordem criada, aceita edição e itens.
- **Em execução:** serviço em andamento.
- **Concluída:** serviço finalizado. A data de conclusão é registrada automaticamente.
- **Cancelada:** atendimento interrompido.

Ordens concluídas e canceladas são consideradas **encerradas** e não podem mais ser editadas.

### 5. Notificações e acompanhamento

1. O backend identifica a mudança de situação.
2. Um evento é publicado no tópico `ordem_situacao_alterada` do Kafka.
3. O consumidor recebe e processa o evento.
4. O sistema envia o e-mail de notificação ao cliente.

## 🗄️ Modelo de dados

![Diagrama entidade-relacionamento](docs/diagrama-er.png)

##  Cache com Redis

- A consulta de uma ordem por id e a listagem de ordens são guardadas no Redis.
- O cache é **apagado automaticamente** quando algo muda: abrir, atualizar, mudar a situação ou excluir uma ordem, e adicionar, alterar ou remover itens.
- Cada entrada expira sozinha depois de alguns minutos (TTL), como proteção extra.

##  Principais endpoints

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/auth/login` | Login (retorna o token JWT) |
| `GET` | `/api/ordens` | Lista as ordens |
| `GET` | `/api/ordens/{id}` | Busca uma ordem |
| `POST` | `/api/ordens` | Abre uma ordem |
| `PUT` | `/api/ordens/{id}` | Atualiza uma ordem |
| `PATCH` | `/api/ordens/{id}/situacao` | Altera a situação da ordem |
| `DELETE` | `/api/ordens/{id}` | Exclui uma ordem |

Todas as rotas, exceto o login, exigem o cabeçalho `Authorization: Bearer <token>`. Clientes, aparelhos, técnicos, serviços e usuários seguem o mesmo padrão de CRUD.

## 📁 Estrutura do Projeto

```bash
Assistencia_tecnica/
├── backend/                  # Aplicação Spring Boot (Java 21)
│   ├── src/main/java/        # Controllers, services, repositories, models, DTOs, config
│   ├── src/main/resources/   # application.properties e migrations do Flyway
│   └── pom.xml               # Configuração e dependências do Maven
│
├── frontend/                 # Sistema web em Angular
│   ├── src/                  # Componentes, serviços, páginas do Angular, interceptor e guard
│   └── package.json          # Dependências do Node.js
│
├── docs/                     # Diagramas (ex.: diagrama-er.png)
└── docker-compose.yml        # PostgreSQL, Kafka, Redis, Backend e Frontend
```

##  Como Rodar

### Pré-requisitos

- **Java 21**
- **Node.js** e **npm**
- **Angular CLI**
- **Docker Desktop**

### Passos para executar

#### 1. Clonar o repositório e entrar na pasta

```bash
git clone https://github.com/Projeto-Desenvolvimento-Web-II/Assistencia_tecnica.git
cd Assistencia_tecnica
```

#### 2. Opção 1: tudo com Docker Compose 

```bash
docker-compose up -d --build
```
Sobe PostgreSQL, Kafka, Redis, backend e frontend. Quando terminar, acesse:

- Sistema (frontend): [http://localhost:4200](http://localhost:4200)
- API (backend): [http://localhost:8080](http://localhost:8080)

Nessa opção não é preciso rodar o backend nem o frontend à mão (passos da opção 2).

#### 2. Opção 2: desenvolvimento local

Suba só a infraestrutura:

```bash
docker-compose up -d postgres kafka redis
```

Inicie o backend:

```bash
cd backend
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd spring-boot:run`. O Flyway executa as migrações automaticamente.

Inicie o frontend em outro terminal:

```bash
cd frontend
npm install
ng serve
```

Acesse [http://localhost:4200](http://localhost:4200) e entre com um usuário cadastrado (Admin).


### Portas utilizadas

| Serviço | Porta no computador |
|---|---|
| Backend | 8080 |
| Frontend (`ng serve`) | 4200 |
| PostgreSQL | 5433 |
| Kafka | 19092 |
| Redis | 6379 |


## 🗃️ Banco de dados

O sistema usa PostgreSQL. As migrations ficam em `backend/src/main/resources/db/migration` e o Flyway cria e atualiza a estrutura automaticamente, mantendo o versionamento do esquema. Migrations já aplicadas nunca devem ser editadas: mudanças entram em uma nova versão (`V14`, `V15`...).
