<div align="center">

# O Churrasqueiro — Sistema em Arquitetura de Microsserviços

![Java](https://img.shields.io/badge/Java-17%20%2F%2021-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3%20%2F%204-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192?style=for-the-badge&logo=postgresql&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-3.8-231F20?style=for-the-badge&logo=apache-kafka&logoColor=white)
![Nginx](https://img.shields.io/badge/Nginx-Proxy_Reverso-009639?style=for-the-badge&logo=nginx&logoColor=white)
![Prometheus](https://img.shields.io/badge/Prometheus-E6522C?style=for-the-badge&logo=prometheus&logoColor=white)
![Grafana](https://img.shields.io/badge/Grafana-F46800?style=for-the-badge&logo=grafana&logoColor=white)
![Docker](https://img.shields.io/badge/Docker_%2F_Podman-2496ED?style=for-the-badge&logo=docker&logoColor=white)

<p align="center">
  <b>Plataforma completa de atendimento, cardápio digital, mapa visual de mesas, KDS da cozinha em tempo real, observabilidade e deploy automatizado na AWS.</b>
</p>

</div>

---

## Sobre o Sistema

O **O Churrasqueiro** é uma aplicação web completa construída em arquitetura de microsserviços containerizados, com proxy reverso Nginx, mensageria assíncrona com Apache Kafka, banco PostgreSQL, autenticação stateless com JWT + BCrypt, documentação interativa Swagger/OpenAPI nos 3 serviços, monitoramento com Prometheus + Grafana + Uptime Kuma e pipeline CI/CD no GitHub Actions para AWS EC2.

---

## Arquitetura do Sistema e Portas

```text
                      ┌─────────────────────────────────────────┐
                      │         Cliente / Funcionário           │
                      └────────────────────┬────────────────────┘
                                           │ HTTP (80 / 8080)
                                           ▼
                      ┌─────────────────────────────────────────┐
                      │      Nginx (Frontend + API Gateway)     │
                      └───────┬────────────┬────────────┬───────┘
                              │            │            │
             /api/(auth|func) │  /api/prod │  /api/ped  │
                              ▼            ▼            ▼
                    ┌─────────────┐ ┌─────────────┐ ┌─────────────┐
                    │gestao-serv. │ │cardapio-srv │ │pedidos-srv  │
                    │  (:8081)    │ │  (:8082)    │ │  (:8083)    │
                    └──────┬──────┘ └──────┬──────┘ └──────┬──────┘
                           │               │               │
                           └───────────────┼───────────────┘
                                           │
                    ┌──────────────────────┴──────────────────────┐
                    ▼                                             ▼
          ┌──────────────────┐                          ┌──────────────────┐
          │ PostgreSQL (5432)│                          │Apache Kafka(9092)│
          │ Adminer (:8088)  │                          │Kafka UI (:8085)  │
          └──────────────────┘                          └──────────────────┘
                                           ▲
                    ┌──────────────────────┴──────────────────────┐
                    │  Observabilidade & Disponibilidade          │
                    │  Prometheus (:9090) • Grafana (:3000)       │
                    │  Uptime Kuma (:3001)                        │
                    └─────────────────────────────────────────────┘
```

| Serviço / Container | Porta | Tecnologia | Responsabilidades |
| :--- | :---: | :--- | :--- |
| **`frontend`** (Nginx) | `80` / `8080` | HTML5, CSS3, JS, Nginx | Frontend estático e proxy reverso para `/api/*`. |
| **`gestao-service`** | `8081` | Spring Boot 4, Security, JWT, Kafka | Login JWT + BCrypt, CRUD de colaboradores, recuperação de senha via Kafka (`recuperacao-senha`). |
| **`cardapio-service`** | `8082` | Spring Boot 4, JPA, Spring Cache | Catálogo com 41 produtos, estatísticas, pausar/ativar venda e cache em memória. |
| **`pedidos-service`** | `8083` | Spring Boot 3, JPA | Comandas presenciais/delivery/retirada, fila KDS, dashboard financeiro (`/resumo`). |
| **`postgres`** | `5432` | PostgreSQL 16 Alpine | Banco relacional persistido (`churrasqueiro_db`). |
| **`kafka` & `kafka-ui`** | `9092` / `8085` | Apache Kafka 3.8 (KRaft) | Mensageria de eventos e visualização de tópicos. |
| **`prometheus` & `grafana`** | `9090` / `3000` | Prometheus + Grafana | Coleta `/actuator/prometheus` dos 3 serviços e dashboard em tempo real. |
| **`uptime-kuma`** | `3001` | Uptime Kuma | Monitoramento visual de disponibilidade (`UP`/`DOWN`) dos serviços e banco. |
| **`adminer`** | `8088` | Adminer | Gerenciador web do PostgreSQL. |

---

## Principais Funcionalidades

- **Fluxo do Cliente (`index.html` e `cardapio.html`):**
  - Escolha entre **Delivery** (com busca automática de endereço via **ViaCEP**) ou **Retirada no Balcão**.
  - Cardápio com **41 itens reais**, filtros por categoria, busca, ordenação e envio de pedido com número de comanda.
- **Gestão do Cardápio & Atendimento (`cardapio.html`):**
  - Funcionários logados podem **criar/editar/pausar/excluir produtos** e também **abrir comandas** escolhendo mesas disponíveis em combobox (`Mesa 01` a `Mesa 08`).
- **Mapa Visual de Mesas & Acompanhamento (`pedidos-cliente.html`):**
  - Planta do salão com **desenho top-down de cada mesa e 4 cadeiras** (verde para **Livre**, cinza para **Ocupada** com nome do cliente, comanda, status e total) + seção separada para Delivery/Retirada.
  - Linha do tempo em tempo real do pedido (`Recebido` → `Na Chapa` → `Pronto` → `Entregue`).
- **Cozinha KDS & Dashboard Financeiro (`pedidos-cozinha.html`):**
  - Fila em tempo real para avançar status dos pedidos e painel financeiro consolidado via `GET /api/pedidos/resumo`.
- **Gestão de Equipe & Segurança (`equipe.html` e `login.html`):**
  - Autenticação **JWT** com senhas em **BCrypt** e controle de acesso via Spring Security.
  - Fluxo **"Esqueci a senha?"** assíncrono via **Apache Kafka** (tópico `recuperacao-senha`).
- **Documentação Swagger / OpenAPI 3:**
  - Endpoints e DTOs documentados nos 3 microsserviços.

---

## Estrutura de Pastas

```text
Churrasqueiro-web2/
├── .github/workflows/ci-cd.yml      # Pipeline CI/CD (Build, Testes e Deploy via SSH na AWS EC2)
├── docker-compose.yml               # Orquestração completa dos 10 containers
├── nginx.conf                       # Proxy reverso /api/* e servidor web
├── observability/
│   ├── prometheus.yml               # Scrape dos endpoints /actuator/prometheus
│   └── grafana/                     # Datasource e dashboard provisionados automaticamente
├── backend/
│   ├── gestao-service/              # Auth JWT, Equipe, Kafka (Porta 8081)
│   ├── cardapio-service/            # Produtos, Cache (Porta 8082)
│   └── pedidos-service/             # Pedidos, KDS, Resumo Financeiro (Porta 8083)
└── frontend/
    ├── index.html                   # Landing page (Delivery / Retirada + ViaCEP)
    ├── login/                       # Login e Recuperação de Senha (Kafka)
    ├── cardapio/                    # Cardápio, Comanda e Gestão de Produtos
    ├── pedidos-cliente/             # Mapa Visual de Mesas e Status do Pedido
    ├── pedidos-cozinha/             # Painel KDS da Cozinha e Resumo Financeiro
    ├── equipe/                      # Gestão de Colaboradores
    └── shared/                      # Autenticação JWT compartilhada e estilos base
```

---

## Como Executar com Docker / Podman

Na raiz do projeto, suba toda a stack com um único comando:

```bash
docker compose up -d --build
```
*(No Windows com Podman: `podman compose up -d --build`)*

### URLs de Acesso (Localhost)

| Serviço | URL | Credenciais Padrão |
| :--- | :--- | :--- |
| **Aplicação Web (Site)** | `http://localhost:8080` | Admin: `admin@hamburgueria.com` / `admin123` |
| **Swagger — Gestão** | `http://localhost:8081/swagger-ui.html` | — |
| **Swagger — Cardápio** | `http://localhost:8082/swagger-ui.html` | — |
| **Swagger — Pedidos** | `http://localhost:8083/swagger-ui.html` | — |
| **Grafana** | `http://localhost:3000/d/churrasqueiro-overview` | `admin` / `admin` |
| **Prometheus** | `http://localhost:9090/targets` | — |
| **Uptime Kuma** | `http://localhost:3001` | Cadastro no 1º acesso |
| **Kafka UI** | `http://localhost:8085` | — |
| **Adminer (PostgreSQL)** | `http://localhost:8088` | Server: `postgres` · User/Pass: `postgres` · DB: `churrasqueiro_db` |

---

## Testes Automatizados e CI/CD

- **Backend:** testes unitários e de integração com JUnit 5 / Spring Boot Test (cache em `cardapio-service`, regras de pedido em `pedidos-service`, JWT e segurança em `gestao-service`).
- **GitHub Actions (`.github/workflows/ci-cd.yml`):**
  - Em `develop` e `main`: compila e testa os 3 microsserviços com PostgreSQL de serviço e valida o frontend.
  - Em push/merge na `main`: realiza deploy automático via SSH na instância **AWS EC2**.

---

## Autores

- **Ingrid Vitória**
- **Victor Montes**
