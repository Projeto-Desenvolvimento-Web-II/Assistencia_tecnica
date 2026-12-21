
# 🛠️ Assistência Técnica — TechRepair

Sistema web para gerenciamento de uma assistência técnica, desenvolvido para facilitar o controle de clientes, aparelhos, serviços, ordens de serviço, técnicos e usuários.

O sistema permite registrar clientes e dispositivos, abrir ordens de serviço, acompanhar o andamento das manutenções e notificar automaticamente os clientes por e-mail sobre mudanças de situação.

A aplicação utiliza uma arquitetura containerizada e orquestrada com Kubernetes, hospedada na AWS, com integração contínua e implantação automatizada por meio do GitHub Actions.

## 💻 Tecnologias

| Camada | Tecnologias |
|---|---|
| **Backend** | Java 21, Spring Boot 4.1, Spring Web, Spring Data JPA (Hibernate), Spring Security (OAuth2), Spring Kafka, Spring Data Redis / Spring Cache, Spring Mail e Lombok |
| **Frontend** | Angular, TypeScript, HTML5 e SCSS/CSS |
| **Banco de Dados** | PostgreSQL 16 |
| **Versionamento do Banco** | Flyway |
| **Cache** | Redis 7 |
| **Mensageria** | Apache Kafka (modo KRaft) |
| **Autenticação** | JWT assinado com chaves RSA (RS256) e senhas com BCrypt |
| **Containerização** | Docker |
| **Orquestração** | Kubernetes (K3s) |
| **Ingress Controller** | Traefik |
| **Infraestrutura Cloud** | AWS EC2 |
| **Segurança da Comunicação** | HTTPS/TLS, Let's Encrypt e Certbot |
| **CI/CD** | GitHub Actions, Docker Hub e Systemd |
| **Ferramentas** | Maven, npm, Git, kubectl e jq |

## 📋 Sobre o sistema

- **CRUD:** gestão de clientes, técnicos, aparelhos, serviços, ordens de serviço (OS) e usuários através da interface web.
- **Itens da ordem:** serviços adicionados a cada OS, com quantidade e preço unitário. O total é calculado automaticamente.
- **Autenticação com JWT:** login por e-mail e senha. O token carrega o perfil do usuário (Admin ou Técnico) e é enviado nas requisições autenticadas ao backend.
- **Eventos com Kafka:** a cada mudança de situação de uma OS, o backend publica um evento.
- **Notificações por e-mail:** envio automático de notificações via SMTP Gmail sobre a abertura, atualização e conclusão das ordens de serviço.
- **Cache com Redis:** armazenamento temporário das consultas de ordens de serviço para reduzir acessos ao banco de dados.
- **Versionamento do banco de dados:** migrações gerenciadas pelo Flyway.
- **Infraestrutura containerizada:** PostgreSQL, Kafka, Redis, backend e frontend executados em containers orquestrados pelo Kubernetes.
- **Implantação automatizada:** publicação de novas versões na AWS por meio de uma pipeline CI/CD.

### Regras de negócio principais

- A OS só pode ser atribuída a um **técnico ativo**, e só pode ser aberta com um aparelho existente.
- Itens só podem ser adicionados, alterados ou removidos enquanto a OS estiver **Aberta**.
- Só é possível utilizar **serviços ativos** nos itens.
- Uma OS só pode ser excluída se estiver **Aberta** e sem itens.
- Não é possível excluir um **cliente** que possui aparelhos, nem um **técnico** que possui ordens.

## 🔄 Como funciona o fluxo

O sistema organiza o processo de atendimento da assistência técnica, desde o cadastro do cliente e de seu aparelho até a finalização do serviço.

### 1. Cadastro e gerenciamento

- **Cliente:** registro das informações dos clientes.
- **Aparelho:** cadastro de computadores e celulares vinculados a um cliente, incluindo tipo, marca, modelo, número de série e observações.
- **Técnico:** cadastro dos profissionais responsáveis pelos atendimentos.
- **Serviços:** cadastro dos serviços oferecidos pela assistência técnica, com seus respectivos preços.
- **Usuário:** gerenciamento dos usuários que acessam o sistema, incluindo nome, e-mail, senha e perfil.

### 2. Abertura da ordem de serviço

Com os dados cadastrados, é possível abrir uma ordem de serviço.

- Seleciona-se o aparelho que será atendido e o técnico responsável.
- Registra-se o defeito relatado pelo cliente.
- A ordem recebe automaticamente a situação **Aberta** e a data de abertura.

### 3. Composição da ordem de serviço

Enquanto a ordem estiver aberta, podem ser adicionados os serviços que serão realizados.

Cada item possui o serviço selecionado, a quantidade e o preço unitário. Caso não seja informado um preço, utiliza-se o preço padrão do serviço.

O sistema calcula automaticamente o subtotal de cada item e o valor total da ordem.

### 4. Situações da ordem

- **Aberta:** ordem criada, aceita edição e inclusão de itens.
- **Em execução:** serviço em andamento.
- **Concluída:** serviço finalizado, com registro automático da data de conclusão.
- **Cancelada:** atendimento interrompido.

Ordens concluídas e canceladas são consideradas encerradas e não podem mais ser editadas.

### 5. Notificações e acompanhamento

1. O backend identifica a mudança de situação.
2. Um evento é publicado no tópico `ordem_situacao_alterada` do Kafka.
3. O consumidor recebe e processa o evento.
4. O sistema envia um e-mail de notificação ao cliente.

## 🗄️ Modelo de dados

![Diagrama entidade-relacionamento](docs/diagrama-er.png)

## ⚡ Cache com Redis

O Redis é utilizado para otimizar consultas de ordens de serviço.

- A consulta de uma ordem por ID e a listagem de ordens são armazenadas em cache.
- O cache é invalidado quando uma ordem é criada, atualizada ou excluída.
- Alterações de situação e modificações nos itens de uma ordem também invalidam o cache.
- As entradas possuem tempo de expiração (TTL) como proteção adicional contra dados desatualizados.
- As réplicas do backend compartilham a mesma instância do Redis.

## 🔗 Principais endpoints

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/auth/login` | Login e geração do token JWT |
| `GET` | `/api/ordens` | Lista as ordens |
| `GET` | `/api/ordens/{id}` | Busca uma ordem |
| `POST` | `/api/ordens` | Abre uma ordem |
| `PUT` | `/api/ordens/{id}` | Atualiza uma ordem |
| `PATCH` | `/api/ordens/{id}/situacao` | Altera a situação da ordem |
| `DELETE` | `/api/ordens/{id}` | Exclui uma ordem |

As rotas de negócio protegidas exigem o cabeçalho:

```http
Authorization: Bearer <token>
```

Clientes, aparelhos, técnicos, serviços e usuários seguem o mesmo padrão de CRUD.

## 📁 Estrutura do projeto

```text
Assistencia_tecnica/
├── .github/
│   └── workflows/
│       ├── ci.yml                # Integração contínua
│       └── cd.yml                # Build e publicação das imagens
│
├── backend/
│   ├── src/main/java/            # Controllers, services, repositories, models e DTOs
│   ├── src/main/resources/       # Configurações e migrations do Flyway
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/
│   ├── src/                     # Componentes, serviços, interceptor e guard
│   ├── Dockerfile
│   └── package.json
│
├── kubernetes/
│   ├── backend/                 # Deployment e Service do backend
│   ├── frontend/                # Deployment e Service do frontend
│   ├── postgres/                # Deployment, Service e ConfigMap
│   ├── kafka/                   # StatefulSet, Service e ConfigMap
│   ├── redis/                   # Deployment e Service do Redis
│   ├── ingress/                 # Ingress e TLSStore do Traefik
│   ├── storage-class/           # Classes de armazenamento
│   ├── volumes/                 # PersistentVolumeClaims
│   └── secrets-examples/        # Exemplos de configuração das Secrets
│
├── docs/                        # Diagramas e documentação
└── README.md
```

## ☸️ Arquitetura Kubernetes

O Kubernetes é responsável pela orquestração dos componentes da aplicação, gerenciamento dos containers, recuperação de pods, comunicação entre serviços e atualização das versões em execução.

### Componentes do cluster

| Componente | Recurso Kubernetes | Réplicas | Service |
|---|---|---:|---|
| Frontend | Deployment | 1 | ClusterIP |
| Backend | Deployment | 3 | ClusterIP |
| PostgreSQL | Deployment | 1 | ClusterIP |
| Kafka | StatefulSet | 1 | Headless Service |
| Redis | Deployment | 1 | ClusterIP |
| Traefik | Deployment | 1 | LoadBalancer |

O backend possui três réplicas para distribuir as requisições e aumentar a disponibilidade da aplicação em caso de falha de um pod.

O Kubernetes utiliza ReplicaSets para manter a quantidade desejada de pods em execução.

### Comunicação entre serviços

Os componentes utilizam o DNS interno do Kubernetes para se comunicarem.

| Serviço | Endereço interno | Porta |
|---|---|---:|
| Frontend | `svc-pod-frontend` | 4200 |
| Backend | `svc-pod-backend` | 8080 |
| PostgreSQL | `svc-pod-postgres` | 5432 |
| Kafka | `svc-kafka` | 9092 |
| Redis | `svc-redis` | 6379 |

O frontend utiliza URLs relativas, como `/api/clientes`, permitindo que o Traefik encaminhe as requisições ao backend sem expor diretamente seus Services à internet.

### Armazenamento persistente

O armazenamento do PostgreSQL e do Kafka é gerenciado pelo Kubernetes.

| Componente | Armazenamento solicitado | Reclaim Policy |
|---|---:|---|
| PostgreSQL | 4 GiB | Retain |
| Kafka | 5 GiB | Retain |

São utilizados:

- **StorageClass:** define as características e o provisionador do armazenamento.
- **PersistentVolumeClaim (PVC):** solicita armazenamento persistente.
- **PersistentVolume (PV):** representa o armazenamento provisionado.
- **Volume Mount:** disponibiliza o armazenamento dentro dos containers.

O provisionamento é realizado pelo Local Path Provisioner do K3s. Os dados ficam armazenados no disco da instância EC2.

O Redis é utilizado exclusivamente como cache e não necessita de persistência para o funcionamento desse projeto.

### Monitoramento e recuperação

A infraestrutura utiliza mecanismos do Kubernetes para verificar a disponibilidade dos containers:

- **Startup Probe:** permite o tempo necessário para inicialização da aplicação.
- **Readiness Probe:** verifica se o pod está preparado para receber requisições.
- **Liveness Probe:** identifica containers que precisam ser reiniciados.
- **Resources Requests e Limits:** controlam a solicitação e o limite de recursos dos containers configurados.

## ☁️ Ambiente de produção — AWS

A aplicação está hospedada em uma instância Amazon EC2, utilizando uma distribuição leve do Kubernetes chamada K3s.

### Configuração da instância

| Característica | Configuração |
|---|---|
| Provedor | Amazon Web Services (AWS) |
| Serviço | Amazon EC2 |
| Tipo da instância | t3.large |
| Processadores | 2 vCPUs |
| Memória RAM | 8 GiB |
| Armazenamento | 30 GiB — EBS gp3 |
| Sistema operacional | Ubuntu Server 24.04 LTS |
| Arquitetura | x86_64 |
| Orquestrador | K3s (Kubernetes) |
| Ingress Controller | Traefik |

### Arquitetura de produção

```mermaid
flowchart TD
    U["Usuário / Navegador"] -->|HTTPS 443| T

    subgraph AWS["AWS EC2 - K3s"]
        T["Traefik Ingress Controller"]
        
        T -->|Rota /| FS["Frontend Service"]
        T -->|Rota /api| BS["Backend Service"]

        FS --> F["Angular - 1 réplica"]

        BS --> B1["Backend - Pod 1"]
        BS --> B2["Backend - Pod 2"]
        BS --> B3["Backend - Pod 3"]

        B1 --> P["PostgreSQL"]
        B2 --> P
        B3 --> P

        B1 --> R["Redis"]
        B2 --> R
        B3 --> R

        B1 --> K["Kafka"]
        B2 --> K
        B3 --> K

        P --> PV1[("PVC - 4 GiB")]
        K --> PV2[("PVC - 5 GiB")]
    end
```

### Ingress e HTTPS

O Traefik atua como ponto de entrada da aplicação, recebendo requisições externas e encaminhando-as aos Services internos.

| Rota | Destino |
|---|---|
| `/` | Frontend Angular |
| `/api` | Backend Spring Boot |

A comunicação externa utiliza HTTPS com um certificado TLS emitido pelo Let's Encrypt através do Certbot.

O certificado e sua chave privada são armazenados em uma Secret TLS no Kubernetes. O recurso TLSStore define o certificado padrão apresentado pelo Traefik.

A terminação TLS ocorre no Ingress Controller. A comunicação entre o Traefik e os Services da aplicação ocorre pela rede interna do cluster.

Como o certificado está vinculado ao IP público da EC2 e possui curta duração, sua validade e o endereço da instância precisam ser acompanhados.

### Segurança

O ambiente de produção utiliza:

- Autenticação e autorização por JWT.
- Senhas armazenadas com BCrypt.
- Kubernetes Secrets para credenciais do PostgreSQL, SMTP e chaves JWT.
- Criptografia das Secrets em repouso no datastore do K3s.
- HTTPS para proteção da comunicação externa.
- Security Groups para controle do tráfego de entrada.
- Services internos do tipo ClusterIP para os componentes da aplicação.

As portas do banco de dados, Kafka, Redis, frontend e backend não são abertas diretamente para acesso público.

| Porta | Finalidade | Acesso |
|---|---|---|
| 22 | SSH | Restrito aos administradores autorizados |
| 443 | HTTPS | Restrito aos usuários e redes autorizados |
| 80 | HTTP | Liberado temporariamente quando necessário para validação do certificado |

Credenciais reais, chaves privadas e Secrets de produção não devem ser armazenadas no repositório Git.

### Limitações do ambiente

O cluster utiliza um único nó EC2. Embora o backend possua réplicas para recuperação de falhas individuais dos pods, a arquitetura não oferece alta disponibilidade em caso de indisponibilidade completa da instância.

A renovação e atualização do certificado TLS no Kubernetes ainda exigem intervenção administrativa.

## 🚀 Integração e implantação contínua — CI/CD

A automação utiliza GitHub Actions, Docker Hub e um mecanismo de implantação baseado em pull na instância EC2.

### Integração contínua (CI)

O workflow de CI é executado quando um Pull Request é aberto ou atualizado para a branch `main`.

Durante essa etapa:

1. O código-fonte é obtido do repositório.
2. As imagens Docker do frontend e do backend são construídas.
3. O resultado dos builds é disponibilizado no GitHub Actions.

Essa etapa valida a construção das aplicações antes da integração à branch principal.

### Implantação contínua (CD)

O workflow de CD é executado quando alterações são enviadas à branch `main`, incluindo merges de Pull Requests.

O processo de publicação consiste em:

1. Obter o código-fonte atualizado.
2. Autenticar no Docker Hub utilizando GitHub Actions Secrets.
3. Construir as imagens do frontend e do backend.
4. Versionar as imagens utilizando o SHA do commit (`github.sha`).
5. Publicar as imagens no Docker Hub.

A instância EC2 possui um script de implantação localizado em `/opt/techrepair/deploy.sh`.

Um Systemd Timer executa esse script periodicamente, com intervalo de três minutos após o encerramento da execução anterior.

O script realiza as seguintes operações:

1. Consulta a API do GitHub para identificar a publicação bem-sucedida do workflow CD na branch `main`.
2. Extrai o SHA do commit utilizando `jq`.
3. Compara a versão publicada com as imagens existentes no cluster.
4. Verifica a disponibilidade das imagens no Docker Hub.
5. Atualiza os Deployments utilizando `kubectl set image`.
6. Aguarda a conclusão dos rollouts.
7. Registra a execução implantada para evitar atualizações repetidas.

Caso uma implantação fique incompleta, o script bloqueia novas atualizações automáticas até que o problema seja analisado.

### Fluxo da pipeline

```mermaid
flowchart TD
    A["Desenvolvedor"] --> B["Pull Request"]
    B --> C["GitHub Actions - CI"]
    C --> D["Build frontend e backend"]
    D --> E["Merge na main"]
    E --> F["GitHub Actions - CD"]
    F --> G["Build e versionamento com SHA"]
    G --> H["Docker Hub"]
    F --> I["API do GitHub"]

    subgraph EC2["AWS EC2"]
        J["Systemd Timer"]
        J --> L["deploy.sh"]
        L --> M["Comparacao de versoes"]
        M --> N{"Existe nova versao?"}
        N -->|Sim| O["kubectl set image"]
        O --> P["Rolling Update"]
        N -->|Nao| Q["Mantem versao atual"]
    end

    L -->|Consulta| I
    O -->|Download das imagens| H
    P --> R["Aplicacao atualizada"]
```

A abordagem baseada em pull permite que a própria EC2 consulte novas versões, sem necessidade de liberar conexões SSH dos runners do GitHub Actions.

As alterações nas imagens são automatizadas. Mudanças nos demais manifestos Kubernetes, estratégias de armazenamento e credenciais exigem uma implantação administrativa específica.

O processo também não realiza rollback automático de migrações do banco de dados.

## ▶️ Como executar com Kubernetes

### Pré-requisitos

- Cluster Kubernetes em funcionamento.
- kubectl instalado e configurado para o cluster.
- Local Path Provisioner ou provisionador compatível com as StorageClasses.
- Traefik Ingress Controller.
- Acesso às imagens do frontend e backend no Docker Hub.
- Credenciais do PostgreSQL, SMTP e par de chaves RSA para JWT.

Para executar em um contêiner ou máquina virtual Linux, o K3s é uma alternativa leve. No Windows, também é possível utilizar o Kubernetes do Docker Desktop, desde que o armazenamento e o Ingress Controller sejam configurados corretamente.

### 1. Clonar o repositório

```bash
git clone https://github.com/Projeto-Desenvolvimento-Web-II/Assistencia_tecnica.git
cd Assistencia_tecnica
```

### 2. Configurar as Secrets

Utilize os arquivos de `kubernetes/secrets-examples/` como referência.

Crie uma pasta local:

```bash
mkdir -p kubernetes/secrets
```

Copie os modelos necessários, substitua os valores fictícios pelas configurações do ambiente e utilize um par de chaves RSA próprio.

A pasta de Secrets reais é ignorada pelo Git.

Nunca aplique os arquivos de exemplo contendo valores fictícios diretamente no ambiente de produção.

```bash
kubectl apply -f kubernetes/secrets/
```

### 3. Configurar o armazenamento

```bash
kubectl apply -f kubernetes/storage-class/
kubectl apply -f kubernetes/volumes/pvc.yaml
```

### 4. Implantar a infraestrutura

```bash
kubectl apply -f kubernetes/postgres/
kubectl apply -f kubernetes/kafka/
kubectl apply -f kubernetes/redis/
```

Acompanhe a inicialização:

```bash
kubectl get pods
kubectl get pvc
```

Aguarde os componentes ficarem disponíveis antes de implantar o backend.

### 5. Implantar as aplicações

Confirme que as referências de imagens nos Deployments correspondem a versões disponíveis no Docker Hub.

```bash
kubectl apply -f kubernetes/backend/
kubectl apply -f kubernetes/frontend/
```

Acompanhe os rollouts:

```bash
kubectl rollout status deployment/backend-deployment --timeout=600s
kubectl rollout status deployment/frontend-deployment --timeout=300s
```

### 6. Configurar o acesso

No ambiente de produção, após criar a Secret TLS com o certificado válido:

```bash
kubectl apply -f kubernetes/ingress/
```

Para um ambiente de desenvolvimento local, utilize um Ingress HTTP com as rotas `/` e `/api`, sem as anotações TLS e sem o TLSStore de produção.

O acesso local também pode ser disponibilizado por port-forward do Service do Traefik:

```bash
kubectl port-forward -n kube-system svc/traefik 8081:80
```

Em um cluster local K3s com Ingress HTTP configurado, acesse:

http://localhost:8081

No ambiente de produção, o acesso é realizado por HTTPS através do IP público atual da instância EC2, respeitando as regras do Security Group.

### 7. Verificar os recursos

```bash
kubectl get nodes
kubectl get pods
kubectl get deployments
kubectl get svc
kubectl get ingress
kubectl get pvc
```

No servidor K3s, pode ser necessário executar os comandos kubectl com `sudo`, dependendo das permissões do kubeconfig.

### Portas dos serviços

| Serviço | Porta | Comunicação |
|---|---:|---|
| Traefik HTTPS | 443 | Externa autorizada |
| Frontend | 4200 | Interna |
| Backend | 8080 | Interna |
| PostgreSQL | 5432 | Interna |
| Kafka | 9092 | Interna |
| Redis | 6379 | Interna |

## 🗃️ Banco de dados

O sistema utiliza PostgreSQL e Flyway para gerenciamento e versionamento do banco de dados.

As migrations estão localizadas em:

```text
backend/src/main/resources/db/migration/
```

O Flyway executa as migrações durante a inicialização do backend.

Migrations já aplicadas não devem ser editadas. Alterações na estrutura do banco devem ser adicionadas por meio de novas versões.

O armazenamento persistente permite preservar os dados durante reinicializações e substituições dos pods, desde que o volume e o disco que o contém permaneçam disponíveis.

## 🔧 Comandos úteis

| Finalidade | Comando |
|---|---|
| Listar pods | `kubectl get pods` |
| Listar Deployments | `kubectl get deployments` |
| Listar Services | `kubectl get svc` |
| Verificar volumes | `kubectl get pvc` |
| Verificar Ingress | `kubectl get ingress` |
| Monitorar recursos | `kubectl top pods` |
| Consultar logs do backend | `kubectl logs deployment/backend-deployment` |
| Verificar histórico de atualizações | `kubectl rollout history deployment/backend-deployment` |
| Verificar Timer do CD | `sudo systemctl list-timers techrepair-deploy.timer` |
| Consultar logs do CD | `sudo journalctl -u techrepair-deploy.service -n 30` |

---
