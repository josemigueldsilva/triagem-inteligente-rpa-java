# Triagem Inteligente de Chamados com RPA e IA

![Java 17+](https://img.shields.io/badge/Java-17%2B-007396)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)
![Selenium 4](https://img.shields.io/badge/Selenium-4-43B02A)
![MySQL 8.4](https://img.shields.io/badge/MySQL-8.4-4479A1)
![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ED)

Robô em Java que entra em um portal corporativo, lê a fila de chamados, classifica cada um com IA generativa, grava o
resultado no MySQL, dispara alertas para o que é crítico e entrega um relatório em PDF.

O projeto roda por completo na sua máquina, **sem chave de API e sem depender de sites externos**: o portal é uma
aplicação simulada incluída no repositório, e a IA tem um modo local.

## Como rodar

Pré-requisito: Docker com Docker Compose.

```bash
docker compose up --build
```

O comando sobe o MySQL e o portal, espera os dois ficarem saudáveis e executa o robô uma vez. A primeira execução
demora alguns minutos por causa do download das imagens. Ao final:

| O quê | Onde |
|---|---|
| Relatório em PDF | `saida/relatorios/` |
| Logs em JSON | `saida/logs/robo.json` |
| Screenshots de falhas | `saida/evidencias/` |
| Portal simulado | http://localhost:8081 (`robo.triagem` / `demo123`) |

Para executar o robô de novo, sem recriar o ambiente:

```bash
docker compose run --rm robo
```

Na segunda vez, os 10 chamados aparecem como ignorados: eles já foram concluídos.

## Arquitetura

```mermaid
flowchart LR
    subgraph compose[Docker Compose]
        portal[Portal simulado<br/>Spring Boot + Thymeleaf]
        subgraph robo[Robô de triagem]
            orq[Orquestrador]
            proc[Processador<br/>de chamado]
            sel[Coleta<br/>Selenium headless]
            cls[Classificação]
            ale[Alertas]
            rel[Relatório PDF]
        end
        db[(MySQL 8.4)]
    end
    gemini[API do Gemini]
    mock[Classificador local]
    hook[Webhook<br/>Slack, Google Chat...]

    orq --> proc
    orq --> rel
    proc --> sel --> portal
    proc --> cls
    cls -->|IA_MODO=gemini| gemini
    cls -->|IA_MODO=mock<br/>ou fallback| mock
    proc --> ale
    ale -.opcional.-> hook
    proc --> db
    ale --> db
```

### Caminho de um chamado

```mermaid
stateDiagram-v2
    [*] --> EM_PROCESSAMENTO: reserva no banco
    EM_PROCESSAMENTO --> CONCLUIDO: coletado, classificado e gravado
    EM_PROCESSAMENTO --> FALHA: tentativas esgotadas (gera alerta)
    FALHA --> EM_PROCESSAMENTO: próxima execução
    EM_PROCESSAMENTO --> EM_PROCESSAMENTO: reserva abandonada há mais de 10 min
    CONCLUIDO --> [*]: nunca é reprocessado
```

### Estrutura

```
├── portal-simulado/     Sistema corporativo fictício: login, fila paginada e detalhe
├── robo-triagem/
│   └── src/main/java/br/com/triagem/robo/
│       ├── coleta/        Selenium, Page Objects e captura de evidências
│       ├── ia/            Contrato do classificador, Gemini e versão local
│       ├── servico/       Regras: orquestração, duplicidade, retentativa, alertas
│       ├── relatorio/     PDF
│       ├── persistencia/  Entidades e repositórios JPA
│       ├── dominio/       Enums e records
│       └── log/           Contexto dos logs (chamado e etapa)
├── Dockerfile           Um build Maven, duas imagens
└── docker-compose.yml
```

## Stack

Java 17, Spring Boot 3.5, Selenium 4, Google Gemini via `RestClient`, MySQL 8.4, Flyway, Spring Data JPA, Spring Retry,
OpenPDF, JUnit 5, Mockito, Docker.

## Exemplos de saída

Relatório gerado ao final da execução:

![Relatório em PDF](docs/imagens/relatorio.png)

Log do console, com chamado e etapa em toda linha:

```
15:46:03.765 INFO  [chamado=-] [etapa=COLETA] 10 chamados pendentes na fila
15:46:04.040 INFO  [chamado=CH-1001] [etapa=CLASSIFICACAO] Classificado como SUPORTE_TECNICO com prioridade CRITICA (origem MOCK)
15:46:04.234 ERROR [chamado=CH-1001] [etapa=ALERTA] Chamado CH-1001 classificado como CRITICA (SUPORTE_TECNICO). ...
15:46:08.319 INFO  [chamado=-] [etapa=FIM] Execução 1 CONCLUIDA: lidos=10, sucesso=10, falha=0, ignorados=0
```

O mesmo evento no arquivo JSON, pronto para ELK, Loki ou Datadog:

```json
{"timestamp":"2026-12-22T15:46:04.040264808-03:00","mensagem":"Classificado como SUPORTE_TECNICO com prioridade CRITICA (origem MOCK)","nivel":"INFO","etapa":"CLASSIFICACAO","idChamado":"CH-1001"}
```

Resposta exigida da IA:

```json
{
  "categoria": "JURIDICO",
  "prioridade": "CRITICA",
  "resumoExecutivo": "Intimação trabalhista com liminar e prazo de 24 horas.",
  "acaoSugerida": "Encaminhar ao Jurídico e acionar o responsável imediatamente."
}
```

O processo termina com código `0` (tudo certo), `2` (concluiu, mas houve chamados com falha) ou `1` (execução abortada),
o que permite a um agendador reagir ao resultado.

## Configuração

Tudo funciona sem configuração. Para mudar algo, copie `.env.example` para `.env`.

**Usar o Gemini de verdade:**

```properties
IA_MODO=gemini
GEMINI_API_KEY=sua-chave
IA_FALLBACK_MOCK=true
```

**Ver as retentativas em ação:** com `PORTAL_FALHAS_SIMULADAS=2`, o portal responde 503 nos primeiros acessos. O robô
salva a tela, espera, abre um navegador novo e segue:

```
WARN [etapa=COLETA] Evidência da falha salva em saida/evidencias/20261222-155135-355_fila.png
WARN [etapa=COLETA] Tentativa 1 de 3 falhou: leitura da fila erro="Falha de navegação: o portal exibiu "Erro 503: Service Unavailable""
INFO [etapa=COLETA] Login realizado no portal
INFO [etapa=COLETA] 10 chamados pendentes na fila
```

**Receber alertas:** preencha `ALERTA_WEBHOOK_URL` com um webhook que aceite `{"text": "..."}`. Com ou sem webhook, o
alerta sempre vai para a tabela `alerta` e para o log.

## Decisões técnicas

| Decisão | Motivo |
|---|---|
| **Idempotência no banco, não em memória** | A chave única em `numero` e um `UPDATE` condicional atômico garantem um só processamento, mesmo com dois robôs ao mesmo tempo. |
| **Falha temporária e permanente são tipos diferentes** | Timeout, 429 e 5xx são repetidos com backoff exponencial. Senha ou chave inválida param na hora: insistir só bloquearia o usuário. |
| **Navegador novo a cada retentativa** | Custa alguns segundos e elimina erros causados por sessão ou página em estado inválido. |
| **JSON Schema na chamada e validação na volta** | O Gemini recebe o formato esperado, mas a resposta ainda é conferida. Se vier fora do contrato, conta como falha temporária. |
| **Texto do chamado tratado como dado** | A instrução de sistema manda ignorar comandos dentro do chamado, para reduzir o risco de prompt injection. |
| **Fallback identificado** | Quando a regra local substitui a IA, a origem é gravada como `MOCK_FALLBACK`, o que permite revisar esses casos. |
| **Alerta gravado antes do envio** | Se o processo cair durante o webhook, o alerta permanece na tabela como `PENDENTE`. |
| **O robô executa e termina** | O agendamento fica com cron, Kubernetes CronJob ou similar, sem um processo parado consumindo memória. |

## Testes

```bash
mvn test
```

São 57 testes com JUnit 5 e Mockito, sem necessidade de Docker, navegador ou internet. Cobrem classificação, fallback,
duplicidade (inclusive a corrida entre dois robôs), backoff, regras de alerta, isolamento de falhas, contrato com a API
do Gemini, evidências, PDF e o portal.

## Desenvolvimento sem Docker para o robô

Requer Java 17+, Maven e Chrome instalado. O Selenium baixa o driver compatível.

```bash
docker compose up -d --build mysql portal
mvn package
java -jar robo-triagem/target/robo-triagem.jar
```

Para acompanhar o navegador trabalhando, defina `SELENIUM_HEADLESS=false` no `.env`.

## Limitações e próximos passos

- O classificador local usa palavras-chave. Ele serve para demonstração e contingência, não substitui a IA.
- As credenciais padrão são de demonstração. Em produção, devem vir de um cofre de segredos.
- Com o Gemini ativo, o texto do chamado é enviado ao Google. Dados reais pedem mascaramento antes do envio (LGPD).
- O Flyway avisa que ainda não foi testado com o MySQL 8.4. As migrations usam SQL básico e funcionam normalmente.
- Próximos passos: testes de integração com Testcontainers, pipeline de CI e painel de métricas.
