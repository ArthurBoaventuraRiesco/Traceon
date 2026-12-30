# Traceon

> Transformando logs em respostas.

O **Traceon** é uma plataforma de análise e diagnóstico de logs desenvolvida para auxiliar profissionais de Desenvolvimento, QA e Suporte Técnico na identificação, investigação e compreensão de erros em sistemas.

A proposta é simplificar a análise de arquivos de log, centralizando informações importantes, identificando padrões de falhas e facilitando o processo de diagnóstico de problemas.

## Objetivo do projeto

Desenvolver uma ferramenta capaz de importar, processar e analisar arquivos de log, oferecendo uma visão organizada dos eventos registrados e auxiliando na identificação de possíveis causas de problemas.

O Traceon também tem como objetivo aplicar boas práticas de desenvolvimento backend, arquitetura de APIs REST, testes automatizados, tratamento de exceções e organização de código utilizando o ecossistema Java.

## Funcionalidades planejadas

### MVP — Primeira versão

- [x] Importação de arquivos `.log` e `.txt`.
- [x] Leitura e processamento de registros.
- [x] Identificação de níveis de log (INFO, WARN, ERROR e DEBUG).
- [x] Filtragem de registros por nível de severidade.
- [x] Pesquisa por palavras-chave.
- [x] Identificação e agrupamento de erros semelhantes.
- [x] Estatísticas de ocorrências.
- [x] Exportação de relatórios de análise.
- [x] Histórico de análises realizadas.

## Tecnologias

| Tecnologia | Finalidade |
|---|---|
| Java | Linguagem principal |
| Spring Boot | Framework backend |
| Spring Web | Desenvolvimento da API REST |
| Maven | Gerenciamento de dependências |
| JUnit 5 | Testes automatizados |
| Mockito | Simulação de dependências |
| Git | Controle de versão |

## Arquitetura inicial

O Traceon será desenvolvido inicialmente como uma aplicação backend utilizando arquitetura em camadas, buscando manter responsabilidades bem definidas e facilitar a manutenção e evolução do sistema.

```text
backend/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── traceon/
│   │   │       ├── controller/
│   │   │       ├── service/
│   │   │       ├── repository/
│   │   │       ├── model/
│   │   │       ├── dto/
│   │   │       ├── exception/
│   │   │       └── TraceonApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/
│           └── traceon/
└── pom.xml
```

## Executando o backend

Requisitos: JDK 21 ou superior compatível com o projeto. O Maven Wrapper fixa o Maven em 3.10.0 e verifica o checksum SHA-256 da distribuição. O primeiro uso pode baixar o Maven automaticamente.

```bash
cd backend
./mvnw spring-boot:run
# Em outro terminal, a partir de backend:
./mvnw clean verify
```

No Windows, use `mvnw.cmd` (no PowerShell, `.\mvnw.cmd`). O Maven global (`mvn`) continua sendo uma alternativa. Os testes com PostgreSQL real exigem a configuração descrita na seção de persistência.

## Executando o frontend

O frontend usa React, TypeScript e Vite com Node.js 24. Em terminais separados, inicie o backend (porta 8080) e execute:

```bash
cd frontend
npm ci
npm run dev
```

Abra `http://localhost:5173` (no Codespaces, utilize a porta 5173 encaminhada como privada). O Vite encaminha `/api` para o backend local, sem exigir configuração permissiva de CORS. A tela inicial verifica `GET /api/health` e permite repetir a verificação. A interface permite analisar arquivos e investigar registros.

Use `npm test` para os testes e `npm run build` para verificar TypeScript e gerar a distribuição. O workflow Frontend CI executa instalação reproduzível, testes e build quando arquivos do frontend são alterados. Para produção, sirva o frontend e encaminhe `/api` para a API na mesma origem; a configuração do proxy do Vite é destinada ao desenvolvimento.

Na tela inicial, selecione um arquivo UTF-8 .log ou .txt de até 1 MB e clique em **Analisar arquivo**. A API valida e interpreta o conteúdo. A interface oferece:

- Registros paginados, filtro por severidade e busca por mensagem, combináveis.
- Estatísticas do arquivo completo e agrupamento de erros semelhantes sob demanda.
- Download do CSV respeitando os filtros ativos.
- Histórico sincronizado das operações; os metadados ficam em memória por padrão e o PostgreSQL é opcional.

Use somente logs sintéticos ou autorizados.

### Testes do frontend e integração

No diretório frontend:

~~~bash
npm ci
npm test
npm run build
# Com backend e Vite já em execução, inclui o teste real da API:
TRACEON_INTEGRATION_URL=http://127.0.0.1:5173 npm test
# E2E com Chromium (o Playwright inicia os serviços se necessário):
npx playwright install chromium
npm run test:e2e
~~~

Os testes E2E usam arquivos sintéticos e cobrem upload, validação, filtros, paginação, agrupamento, exportação e histórico. O workflow E2E CI executa os cenários no GitHub Actions.

## Fluxo de funcionamento

1. O usuário envia um arquivo de log através da API.
2. O sistema realiza a leitura e validação do arquivo.
3. Os registros são processados e classificados.
4. O mecanismo de análise identifica erros e ocorrências relevantes.
5. Os resultados são organizados e disponibilizados para consulta.
6. O usuário pode gerar relatórios com os resultados encontrados.

## Estatísticas de logs

O endpoint `POST /api/logs/analyze/statistics` recebe um arquivo `.log` ou `.txt` UTF-8 no campo multipart `file`.

Exemplo de resposta:

```json
{
  "totalLogs": 4,
  "infoCount": 1,
  "warnCount": 1,
  "errorCount": 1,
  "debugCount": 1,
  "errorPercentage": 25.0
}
```

A contagem considera apenas registros interpretados pelo analisador. O percentual de erros é arredondado para duas casas decimais e vale zero quando não há registros válidos.

## Exportação de registros em CSV

O endpoint `POST /api/logs/analyze/export/csv` recebe o arquivo `.log` ou `.txt` UTF-8 no campo multipart `file` e aceita os filtros opcionais `level` e `keyword`, com a mesma semântica da análise de registros.

A resposta é um download `traceon-report.csv` (UTF-8, separador vírgula, linhas CRLF), com as colunas `timestamp`, `level` e `message`. Sem correspondências, o CSV contém apenas o cabeçalho.

Exemplo de requisição:

```bash
curl -X POST -F 'file=@application.log' 'http://localhost:8080/api/logs/analyze/export/csv?level=ERROR&keyword=timeout' -o traceon-report.csv
```

As mensagens são delimitadas por aspas e as aspas internas são duplicadas. Prefixos potencialmente interpretados como fórmulas de planilha recebem um apóstrofo como medida preventiva; isso pode alterar a representação da mensagem exportada. O CSV não inclui estatísticas agregadas nem grupos de erros nesta etapa.

## Histórico de análises

Cada processamento bem-sucedido de um arquivo (registros, grupos de erros, estatísticas ou exportação CSV) cria um registro no histórico, com identificador UUID, data/hora UTC, tipo de operação e estatísticas do arquivo completo, antes dos filtros. Requisições inválidas não geram registros. Arquivos válidos sem linhas reconhecidas geram estatísticas zeradas.

- `GET /api/logs/history`: lista os registros do mais recente ao mais antigo.
- `GET /api/logs/history/{id}`: consulta um registro pelo UUID; retorna HTTP 404 se não existir.

Por padrão, o modo em memória armazena os 100 registros mais recentes por instância e perde os dados ao reiniciar. Com o perfil `postgres`, o histórico persiste no banco; a listagem retorna os 100 registros mais recentes e consultas por UUID também encontram registros mais antigos. Não são armazenados nomes de arquivos, mensagens, conteúdo bruto ou termos de pesquisa. Trata-se de um histórico compartilhado, sem autenticação nesta etapa; utilize apenas dados sintéticos em ambiente de desenvolvimento.

## Persistência com PostgreSQL

A API continua funcionando sem banco no perfil padrão. Para ativar o armazenamento persistente, crie um banco PostgreSQL dedicado ao Traceon e configure as variáveis de ambiente, sem versionar credenciais:

- `TRACEON_DB_URL`: URL JDBC (exemplo: `jdbc:postgresql://localhost:5432/traceon`).
- `TRACEON_DB_USER`: usuário do banco.
- `TRACEON_DB_PASSWORD`: senha do usuário.
- `SPRING_PROFILES_ACTIVE=postgres`: ativa o perfil de persistência.

No diretório `backend`, execute `mvn spring-boot:run`. Na inicialização, o script `db/schema-postgres.sql` cria a tabela e o índice caso não existam; o Hibernate valida o esquema, sem recriá-lo a cada execução. Para evoluir o esquema em produção, será necessário um mecanismo de migrações versionadas.

O armazenamento é selecionado por perfil e isolado por uma interface de repositório. Nenhum conteúdo bruto dos logs é persistido.

Os testes padrão (`mvn test`) não dependem de banco. Para executar também o teste real de persistência, configure as três variáveis de conexão para um **banco dedicado, vazio e descartável** e use `TRACEON_POSTGRES_IT=true mvn test`, sem ativar globalmente o perfil `postgres`. O teste insere dados sintéticos e verifica os registros após recriar o contexto da aplicação.

## Respostas de erro da API

O tratamento global de exceções usa `@RestControllerAdvice`. Os erros tratados pela aplicação retornam JSON com o código HTTP apropriado, mesmo nos endpoints de exportação CSV. Exemplo:

```json
{
  "timestamp": "2026-12-29T15:00:00Z",
  "status": 400,
  "code": "INVALID_FILE_TYPE",
  "message": "Expected a .log or .txt file.",
  "path": "/api/logs/analyze"
}
```

| HTTP | Código | Causa |
|---|---|---|
| 400 | INVALID_FILE_TYPE | Extensão não suportada |
| 400 | INVALID_LOG_CONTENT | Conteúdo com caracteres de controle ou linha acima do limite |
| 400 | INVALID_ENCODING | Arquivo não está em UTF-8 |
| 400 | MISSING_FILE | Arquivo obrigatório ausente |
| 400 | INVALID_PARAMETER | Nível ou UUID inválido |
| 400 | INVALID_MULTIPART | Requisição multipart inválida |
| 404 | ANALYSIS_NOT_FOUND | Análise inexistente |
| 404 | NOT_FOUND | Rota inexistente |
| 405 | METHOD_NOT_ALLOWED | Método HTTP incompatível |
| 413 | FILE_TOO_LARGE | Limite de upload ou requisição excedido |
| 415 | UNSUPPORTED_MEDIA_TYPE | Tipo de conteúdo incompatível |
| 500 | INTERNAL_ERROR | Falha interna inesperada |

As respostas de erro não expõem a mensagem da exceção interna, stack trace, conteúdo bruto do arquivo nem valores de parâmetros de consulta. O caminho da requisição é incluído sem os parâmetros de consulta. Falhas internas são registradas no servidor somente pelo tipo da exceção nesta etapa. Erros gerados antes de a requisição chegar ao Spring MVC (por exemplo, por um proxy externo) podem ter outro formato.

## Segurança e limites do MVP

- Arquivos .log e .txt UTF-8, até 1 MiB (1048576 bytes), com limite de 2 MiB para a requisição multipart. O serviço também limita a leitura a 1 MiB + 1 byte para detectar excesso sem ler fluxos ilimitados.
- Apenas nomes de arquivo sem separadores de caminho ou caracteres de controle; o nome não é usado para gravar arquivos no servidor.
- Rejeita caracteres de controle ISO, exceto tabulação e quebras de linha, e linhas com mais de 32768 unidades UTF-16. Logs com sequências de controle ANSI devem ser convertidos em texto simples antes do envio.
- Respostas das rotas /api/** que chegam aos controllers incluem Cache-Control: no-store e X-Content-Type-Options: nosniff. O CSV já neutraliza prefixos comuns de fórmulas.
- O MVP ainda não implementa autenticação, autorização, isolamento de usuários, rate limiting ou anonimização automática. Mantenha a API privada e use apenas dados sintéticos ou autorizados. Não publique uma instância contendo logs confidenciais.

## Documentação interativa (Swagger UI / OpenAPI)

Com o backend em execução, acesse:

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- Contrato OpenAPI (JSON): http://localhost:8080/v3/api-docs
- Contrato OpenAPI (YAML): http://localhost:8080/v3/api-docs.yaml

No Codespaces, abra a porta 8080 pela aba **Ports** e acrescente o caminho ao endereço encaminhado. Mantenha a porta privada. Na interface Swagger, selecione uma operação, clique em **Try it out**, informe os parâmetros ou envie um arquivo sintético UTF-8 e clique em **Execute**.

A documentação é gerada a partir dos controllers e DTOs. Para desabilitar a documentação e a interface, defina TRACEON_SWAGGER_ENABLED=false. Isso não substitui autenticação ou controle de acesso à API.

## Integração contínua (CI)

[![Backend CI](https://github.com/ArthurBoaventuraRiesco/Traceon/actions/workflows/backend-ci.yml/badge.svg)](https://github.com/ArthurBoaventuraRiesco/Traceon/actions/workflows/backend-ci.yml)

O workflow **Backend CI** executa a compilação, testes e empacotamento via Maven Wrapper com Java 21 a cada push na branch main, pull request para main ou execução manual. Inclui um PostgreSQL 17 temporário, com dados e credenciais exclusivos de teste, para habilitar os testes de integração. A execução ocorre em um runner Linux do GitHub e pode ser consultada na aba Actions do repositório. Não realiza deploy.

## Qualidade e testes

A qualidade será considerada parte fundamental do desenvolvimento do Traceon.

A suíte de testes cobre, entre outros cenários:

- Importação de arquivos válidos e inválidos.
- Processamento de diferentes formatos de log.
- Identificação correta dos níveis de severidade.
- Comportamento diante de arquivos vazios.
- Tratamento de exceções.
- Validação dos endpoints da API.
- Processamento de arquivos maiores.
- Cenários de falha e recuperação.

## Roadmap

### MVP – preparação para a versão 1.0

- Estrutura inicial da aplicação Spring Boot.
- API para importação de arquivos.
- Processamento e classificação de logs.
- Filtros e pesquisa.
- Agrupamento de erros.
- Relatórios básicos.

### Evoluções futuras

- Autenticação e segregação de histórico por usuário antes de implantação pública.

- Detecção de padrões recorrentes.
- Identificação de possíveis causas de falhas.
- Monitoramento e análise em tempo real.
- Integração com outras ferramentas de monitoramento.

---

**Traceon — Transformando logs em respostas.**
