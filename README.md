# Blitech authorization-service

## Descrição

O Blitech authorization-service é uma API de autorização desenvolvido em Java utilizando o Spring Boot.<br>
Ela prove funcionalidades de autenticação e autorização para aplicações utilizando tokens opacos JWT. Incluindo a geração e rotacionamento das chaves de criptogradia RS256.
Existem 3 modelos de autenticação:
- Administrador (usuário de aplicação) que permite o gerencimento do seu controle de acesso e de usuários de serviço.
- Usuário de Serviço que permite a autenticação de aplicação para aplicação.
- Usuário de Domínio que um usuário do AD (domian controler) ter acesso aos recursos de uma aplicação.

## Tecnologias Utilizadas

- Java 17
- Spring Boot 3.2.3
- Spring Data JPA
- Spring Security
- PostgreSQL
- Flyway
- JaCoCo
- SonarQube
- JJWT (Java JWT)
- AWS SDK (Secrets Manager)
- Micrometer OpenTelemetry
- Grafana
- Prometheus
- Loki (Loki4j Logback Appender)
- SpringDoc OpenAPI
- Docker

## Requisitos

- JDK 17
- Gradle
- PostgreSQL
- SonarQube (opcional, para análise de código)

## Build e Execução

### Docker
Subir o docker-compose que está na raiz do projeto:
```bash
docker compose up -d
```

### Variáveis de Ambiente
Configure as seguintes variáveis de ambiente:  

AUTHORIZATION_SECRETS_MANAGER_IMPL: localstack<br>
SPRING_PROFILES_ACTIVE: local

### Compilar o Projeto

Para compilar o projeto, execute o seguinte comando:
```bash
./gradlew clean build
```

### Executar os Testes

Para executar os testes unitários e de repositório, utilize o comando:
```bash
./gradlew test
```

### Testes de Contrato

Os testes de contrato utilizam **Spring Cloud Contract** com contratos YAML em `src/contractTest/resources/contracts/` e classes base em `src/contractTest/java/br/com/blitech/authorization/contract/`.

Para executar somente os testes de contrato:
```bash
./gradlew contractTest
```

Para executar todas as verificações (unitários + contrato):
```bash
./gradlew check
```

Para gerar o JAR de stubs WireMock para os consumidores:
```bash
./gradlew verifierStubsJar
```

### Executar a Aplicação
Para iniciar a aplicação, execute:
```bash
./gradlew bootRun
```

## Documentação da API (OpenAPI)

Com a aplicação em execução (profile `local`, porta `8082`), a documentação fica disponível em:

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8082/swagger-ui/index.html |
| OpenAPI (JSON) | http://localhost:8082/v3/api-docs |
| OpenAPI (YAML) | http://localhost:8082/v3/api-docs.yaml |

Os endpoints protegidos utilizam autenticação **Bearer (JWT)**. Para testá-los pelo Swagger UI, obtenha o token pelo endpoint da tag **Login**, clique em **Authorize** e informe o token.

## Observabilidade (Grafana)

O `docker-compose.yml` sobe a stack de observabilidade local:

| Serviço | URL | Função |
|---|---|---|
| Grafana | http://localhost:3000 | Visualização de métricas e logs |
| Prometheus | http://localhost:9090 | Armazena as métricas (coletadas do OpenTelemetry Collector) |
| OpenTelemetry Collector | http://localhost:4318 | Recebe as métricas OTLP da aplicação |
| Loki | http://localhost:3100 | Armazena os logs da aplicação |

```mermaid
flowchart LR
    App["Aplicação"] -- "métricas OTLP" --> OTel["OTel Collector"] --> Prom["Prometheus"] --> Grafana
    App -- "logs (Loki4j)" --> Loki --> Grafana
```

> As métricas e os logs só são enviados com o profile `local` ativo (`SPRING_PROFILES_ACTIVE=local`).

### Acesso

Acesse http://localhost:3000 com o usuário `admin` e senha `admin` (definida em `GF_SECURITY_ADMIN_PASSWORD` no `docker-compose.yml`).

### Configuração dos datasources

**Loki**: provisionado automaticamente pelo arquivo `docker/grafana/provisioning/datasources/loki.yml`. Caso o datasource não apareça, recrie o container do Grafana:
```bash
docker compose up -d --force-recreate grafana
```

**Prometheus**: cadastre manualmente na primeira execução:
1. Menu lateral **Connections → Data sources → Add new data source**.
2. Selecione **Prometheus**.
3. Em **Connection → Prometheus server URL** informe `http://prometheus:9090`.
4. Clique em **Save & test**.

### Importação do dashboard

O dashboard da aplicação está em `src/main/resources/dashboards/grafana.json` e contém CPU, memória, Apdex, throughput, tempo de resposta, estatísticas por path, circuit breaker e quantidade de logs por nível.

1. Menu lateral **Dashboards → New → Import**.
2. Clique em **Upload dashboard JSON file** e selecione `src/main/resources/dashboards/grafana.json` (ou cole o conteúdo do arquivo).
3. Clique em **Import**.

> [!NOTE]
> Os painéis referenciam o datasource Prometheus pelo uid `de9a912ejypdse`. Se os painéis exibirem *"Datasource not found"*, edite cada painel e selecione o datasource Prometheus, ou em **Dashboard settings → JSON Model** substitua `de9a912ejypdse` pelo uid do seu datasource (visível na URL da página de edição do datasource) e clique em **Save changes**.

Para atualizar o JSON versionado após alterar o dashboard no Grafana: **Share → Export → Export as JSON → Save to file** e substitua o arquivo `src/main/resources/dashboards/grafana.json`.

### Consulta aos logs

Os logs são enviados ao Loki pelo appender configurado em `src/main/resources/logback-spring.xml` com os labels `app`, `host` e `level`.

1. Menu lateral **Explore**.
2. Selecione o datasource **Loki**.
3. Informe a query no modo **Code** (ou monte pelo **Builder**) e clique em **Run query**.
4. Para acompanhar em tempo real, clique em **Live**.

**Rastreamento por traceId**: ao expandir uma linha de log, o campo **traceId** é exibido em *Fields/Links* com o botão **Ver logs do traceId**, que abre uma nova consulta com todos os logs da mesma requisição. O recurso é configurado via *derived fields* no arquivo `docker/grafana/provisioning/datasources/loki.yml`.

Exemplos de queries (LogQL):

| Objetivo | Query |
|---|---|
| Todos os logs | `{app="authorization"}` |
| Somente erros | `{app="authorization", level="ERROR"}` |
| Contém um texto | `{app="authorization"} \|= "Exception"` |
| Não contém um texto | `{app="authorization"} != "actuator"` |
| Logs de uma requisição | `{app="authorization"} \|= "traceId:<traceId>"` |
| Erros por minuto | `sum(count_over_time({app="authorization", level="ERROR"}[1m]))` |

A retenção dos logs é de 7 dias, configurada em `docker/loki/loki-config.yml` (`retention_period`). Os dados do Loki são persistidos em `docker/loki/data`.

## Contribuição

Faça um fork do projeto.<br>
Crie uma branch para sua feature (git checkout -b feature/nova-feature).<br>
Commit suas mudanças (git commit -am 'Adiciona nova feature').<br>
Faça o push para a branch (git push origin feature/nova-feature).<br>
Crie um novo Pull Request.<br>