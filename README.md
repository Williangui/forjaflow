# ForjaFlow

ERP multiempresa para impressão 3D e personalizados: API Java 25/Spring Boot 4 e aplicação web Angular 22 em projetos separados, com PostgreSQL e Flyway.

## Publicar a interface grátis no GitHub Pages

O workflow `.github/workflows/deploy-pages.yml` compila e publica o frontend Angular automaticamente quando há push na branch `master` (ou manualmente pela aba **Actions**). Para usar o GitHub Pages sem custo, deixe o repositório público e, em **Settings → Pages → Build and deployment**, selecione **GitHub Actions**. O endereço será `https://<usuario>.github.io/<repositorio>/` (ou `https://<usuario>.github.io/` para o repositório pessoal).

O GitHub Pages hospeda apenas conteúdo estático: ele não executa a API Spring Boot nem o PostgreSQL. Para conectar as telas ao backend, adicione em **Settings → Secrets and variables → Actions → Variables** a variável `API_BASE_URL` com a URL pública do serviço Render, sem barra final nem caminho `/api` (por exemplo, `https://forjaflow-api.onrender.com`). O workflow injeta esse endereço na build; execute novamente o workflow **Deploy frontend to GitHub Pages** depois de salvar a variável. No Render, configure `APP_CORS_ALLOWED_ORIGINS` com a origem do Pages, sem o caminho do repositório, por exemplo `https://<usuario>.github.io`. Sem ambas as configurações, o frontend não consegue chamar a API.

## Preparar PostgreSQL no Neon

O projeto Neon vinculado a este repositório é `morning-silence-57428289`, branch `production`; o CLI salvou as credenciais localmente em `.env` (arquivo ignorado pelo Git). A aplicação usa as variáveis JDBC abaixo; localmente, elas foram derivadas da `DATABASE_URL` fornecida pelo Neon:

- `SPRING_DATASOURCE_URL`: URL JDBC no formato `jdbc:postgresql://HOST/NEON_DATABASE?sslmode=require`, usando o host e o nome do banco fornecidos pelo Neon. Se usar o endpoint com pooler, o host inclui `-pooler`.
- `SPRING_DATASOURCE_USERNAME`: usuário do banco informado pelo Neon.
- `SPRING_DATASOURCE_PASSWORD`: senha desse usuário.

Ao publicar a API, configure essas três variáveis como secrets/variáveis do serviço de hospedagem, sem colocá-las no repositório, no frontend ou no workflow do GitHub Pages. Se o provedor fornecer somente `DATABASE_URL` em formato `postgresql://...`, converta-a para JDBC (`jdbc:postgresql://HOST/DATABASE?sslmode=require`) e configure usuário e senha separadamente. `SPRING_DATASOURCE_URL` tem prioridade sobre o endereço local padrão; se omitida, o app continua usando PostgreSQL local.

O driver PostgreSQL já está incluído. Ao iniciar a API, Flyway aplica automaticamente as migrations em `src/main/resources/db/migration`; o Hibernate valida o esquema e não cria tabelas. Não é necessário criar tabelas manualmente. O Docker Compose usa as variáveis `SPRING_DATASOURCE_*` quando configuradas; sem elas, continua conectado ao banco local `db`.

O Neon fornece somente o banco: a API Spring Boot ainda precisa ser executada em uma hospedagem compatível. Além disso, arquivos enviados são salvos no disco local por padrão (`FILE_STORAGE_PROVIDER=local`); em uma hospedagem efêmera, configure armazenamento persistente compatível com S3 usando as variáveis `S3_*` ou os arquivos podem se perder ao reiniciar a API.

## Deploy da API no Render

O arquivo `render.yaml` configura um Web Service gratuito que compila a API pelo `Dockerfile`, usa `/actuator/health` para health check e gera um `FORJAFLOW_JWT_SECRET` seguro. Para criar o serviço, conecte o repositório no Render e faça o deploy do Blueprint. No setup ou em **Environment**, preencha os valores secretos solicitados:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`: credenciais JDBC do Neon configuradas na seção acima.
- `APP_ADMIN_USER` e `APP_ADMIN_PASSWORD`: credenciais para entrar no sistema.
- `APP_CORS_ALLOWED_ORIGINS`: origem do frontend publicado, por exemplo `https://<usuario>.github.io` (sem caminho `/repositorio/`). Para mais de uma origem, separe por vírgula.

O Render fornece a porta na variável `PORT`, que a aplicação já usa. Após o deploy, a API ficará em `https://<nome-do-servico>.onrender.com`; use `/actuator/health` para verificar o serviço. O plano gratuito pode suspender o serviço após inatividade, aumentando o tempo da primeira resposta. Ele não fornece disco persistente: arquivos enviados localmente podem desaparecer em reinícios e deploys. Configure armazenamento S3 compatível antes de guardar arquivos importantes.

## Publicar o frontend no Render

O frontend tem um Blueprint independente em `frontend/render.yaml`, separado do Blueprint da API na raiz (`render.yaml`). Assim, cada serviço pode ser criado e atualizado sem alterar o outro. No Render, crie outro Blueprint a partir do mesmo repositório e, durante a configuração, escolha `frontend/render.yaml` como o caminho do Blueprint. Esse arquivo define o site estático gratuito `forjaflow-frontend`, com build Angular e rewrite para suportar atualização em rotas da aplicação.

Configure `API_BASE_URL` nas variáveis do site com a URL HTTPS real do serviço da API (ex.: `https://forjaflow-api.onrender.com`, sem `/api` e sem barra final). No serviço da API, defina `APP_CORS_ALLOWED_ORIGINS` com a origem do site estático — normalmente `https://forjaflow-frontend.onrender.com`, sem caminho nem barra final. Se o Render atribuir outro endereço ao site, use a URL exibida no painel. Após salvar alterações de variáveis, faça novo deploy dos serviços.

## Executar com Docker Compose

1. Copie `.env.example` para `.env` e substitua as senhas de banco e administrador por valores fortes. Gere `FORJAFLOW_JWT_SECRET` com uma chave aleatória Base64 de pelo menos 32 bytes; por exemplo, `docker run --rm node:26-alpine node -e "console.log(require('crypto').randomBytes(32).toString('base64'))"`.
2. Na raiz do projeto, execute `docker compose up --build -d`.
3. Interface Angular: `http://localhost:4200`; API: `http://localhost:8080`; health check público: `http://localhost:8080/actuator/health`.

O Compose inicia PostgreSQL, API e frontend. As portas publicadas ficam restritas ao computador local. Os dados do banco são mantidos no volume `postgres_data`.

Para encerrar sem apagar os dados, execute `docker compose down`. A remoção dos volumes (`docker compose down -v`) apaga permanentemente os dados locais.

Para desenvolvimento local, configure o SDK do projeto e o JDK usado pelo Maven no IntelliJ IDEA como Java 25. Copie `.env.example` para `.env`, ajuste as credenciais e inicie o PostgreSQL com `docker compose up -d db`. No Windows, `.\dev-run.ps1` carrega as variáveis de `.env` e inicia a API; no Linux/macOS, use um terminal configurado com JDK 25, exporte as variáveis de banco e administrador e execute `./mvnw spring-boot:run`. O frontend pode ser iniciado separadamente com `cd frontend && npm ci && npm start`; o proxy Angular encaminha `/api` para `localhost:8080`. Para iniciar todo o ambiente em containers, sem configurar Java ou Node localmente, use `docker compose up --build`; a interface fica em `http://localhost:4200` e a API em `http://localhost:8080`.

## Frontend Angular

O código-fonte fica em `frontend/`, independente do backend. A aplicação usa componentes standalone, rotas lazy-loaded por contexto, Signals para estado local/derivado, Signal Forms para formulários, `httpResource` para consultas reativas e execução zoneless. `core/` contém autenticação, interceptador e acesso compartilhado à API; `features/` organiza telas e fluxos por domínio; `shared/ui/` contém componentes de apresentação reutilizáveis.

O login troca as credenciais configuradas no ambiente por um JWT com validade de 30 minutos. A API exige `Authorization: Bearer <token>` em todas as rotas, exceto login e health check. Em Compose, o Nginx serve a build Angular e encaminha `/api` para o backend; publique o conjunto atrás de HTTPS em produção.

A interface disponibiliza consultas e operações para catálogo e análise de arquivos 3MF, bobinas e insumos, estoque de produtos acabados, pedidos, produção, impressoras/AMS/manutenção, canais de venda e financeiro (incluindo repasses). A integração de autenticação OAuth e sincronização com marketplaces ainda não está implementada.

O dashboard resume pedidos aguardando, ordens de produção ativas, resultado financeiro do mês, alertas de estoque, impressoras e produtos ativos. Também destaca a fila de produção, pedidos recentes, bobinas/itens acabados abaixo do mínimo e horas acumuladas das impressoras.

## Organização do backend

O backend é organizado por bounded context (`catalog`, `inventory`, `marketplace`, `production`, `finance` e `shared`). Em cada contexto, `domain/` contém entidades e regras; `application/` contém casos de uso, DTOs internos e ports de saída em `port/outbound/`; `adapter/inbound/web/` contém controllers e DTOs HTTP; e `adapter/outbound/` contém adaptadores de persistência e integrações externas. Os testes Java espelham esses pacotes em `src/test/java/`.

## API v1

Todas as rotas abaixo exigem JWT Bearer, exceto `POST /api/v1/auth/login` e `/actuator/health`.

O preço de PERSONALIZADOS usa `preço = (custo dos insumos + embalagem + outros custos + taxa fixa) / (1 - comissão% - margem%)`. A comissão e a margem devem somar menos de 100%; valores monetários são arredondados para centavos. A geração de SKU usa a primeira palavra normalizada do nome do produto (até 12 caracteres) seguida de uma sequência bloqueada com `PESSIMISTIC_WRITE`, compartilhada entre produtos e variações e isolada por empresa e segmento (por exemplo, `CANECA-000001`). Produtos legados permanecem no segmento `IMPRESSAO_3D`; as rotas de fatiagem e leitura de 3MF para esse segmento continuam disponíveis.

| Domínio | Método e endpoint | Operação |
|---|---|---|
| Autenticação | `POST` `/api/v1/auth/login` | Trocar usuário e senha por token JWT |
| Catálogo | `GET`, `POST` `/api/v1/products` | Listar e cadastrar produtos; SKU automático com base no nome, sequencial por empresa e segmento |
| Catálogo | `GET`, `PUT`, `DELETE` `/api/v1/products/{id}` | Consultar, atualizar e desativar produto |
| Catálogo | `POST` `/api/v1/products/{id}/variations` | Adicionar variação |
| Catálogo | `PUT` `/api/v1/products/variations/{variationId}/slicing` | Registrar arquivo, tempo, materiais e consumo estimado da fatiagem |
| Precificação | `POST` `/api/v1/pricing/calculate` | Calcular preço sugerido, custo de filamento e energia, comissão e margem |
| Precificação | `GET`/`PUT` `/api/v1/pricing/settings` | Consultar ou salvar os valores padrão do simulador |
| Personalizados | `POST` `/api/v1/pricing/personalizados/simulate` | Simular custo e preço com múltiplos insumos, embalagem, outros custos, comissão, taxa fixa e margem |
| Personalizados | `POST` `/api/v1/pricing/personalizados` | Salvar a ficha de custo como produto do segmento `PERSONALIZADOS` |
| Personalizados | `GET` `/api/v1/pricing/personalizados/{productId}` | Consultar e recalcular uma ficha salva |
| Arquivos | `POST` `/api/v1/files` (multipart: `file`, `type`) | Armazenar projeto de fatiagem ou etiqueta |
| Arquivos | `GET` `/api/v1/files/{id}` | Baixar arquivo armazenado |
| Arquivos | `GET` `/api/v1/files/{id}/slicing-metadata` | Extrair peso, filamentos e tempo estimado de um projeto 3MF |
| Canais e pedidos | `GET`, `POST` `/api/v1/channels` | Listar e cadastrar canais e taxas |
| Canais e pedidos | `GET`, `POST` `/api/v1/orders` | Consultar e registrar pedidos e itens |
| Canais e pedidos | `PUT` `/api/v1/orders/{id}/status` | Atualizar status do pedido com validação de transição |
| Canais e pedidos | `POST` `/api/v1/channels/{channelId}/webhooks` | Registrar evento recebido com deduplicação por ID externo |
| Canais e pedidos | `POST` `/api/v1/channels/{channelId}/webhooks/{eventId}/retry` | Reenfileirar um evento com falha |
| Produção | `GET`, `POST` `/api/v1/printers` | Listar e cadastrar impressoras, incluindo consumo médio em watts |
| Produção | `PUT` `/api/v1/printers/{printerId}` | Atualizar dados e consumo médio da impressora |
| Produção | `PUT` `/api/v1/printers/{printerId}/ams` | Configurar slots AMS e bobinas instaladas |
| Produção | `GET`, `POST` `/api/v1/production-orders` | Consultar a fila e criar ordens de produção |
| Produção | `PUT` `/api/v1/production-orders/{id}/printer` | Atribuir impressora |
| Produção | `PUT` `/api/v1/production-orders/{id}/status` | Avançar Kanban; entrada/saída de produto acabado é transacional |
| Produção | `POST` `/api/v1/production-orders/{id}/print-time` | Registrar horas/minutos de impressão |
| Produção | `POST` `/api/v1/production-orders/{id}/scrap` | Registrar perda e debitar filamento |
| Manutenção | `GET`, `POST` `/api/v1/printers/{printerId}/maintenance` | Consultar e programar manutenção |
| Manutenção | `PUT` `/api/v1/maintenance/{id}/complete` | Concluir uma manutenção pendente |
| Estoque | `GET`, `POST` `/api/v1/inventory/spools` | Listar e cadastrar bobinas |
| Estoque | `GET` `/api/v1/inventory/spools/{spoolId}` | Consultar bobina e alerta |
| Estoque | `GET`, `POST` `/api/v1/inventory/spools/{spoolId}/movements` | Consultar e registrar movimentações |
| Estoque | `GET`, `POST` `/api/v1/inventory/supplies` | Consultar e cadastrar embalagens/insumos |
| Estoque | `POST` `/api/v1/inventory/supplies/{id}/movements` | Registrar compra, consumo, perda, ajuste ou devolução |
| Estoque | `GET` `/api/v1/inventory/finished-goods` | Consultar produtos acabados e alertas de mínimo |
| Estoque | `POST` `/api/v1/inventory/finished-goods/movements` | Ajustar estoque de produto acabado |
| Estoque | `PUT` `/api/v1/inventory/finished-goods/{variationId}/minimum` | Configurar alerta de estoque mínimo |
| Financeiro | `GET`, `POST` `/api/v1/finance/entries` | Consultar por período e registrar lançamentos |
| Financeiro | `GET` `/api/v1/finance/profit-loss?from=AAAA-MM-DD&to=AAAA-MM-DD` | DRE simplificada por moeda |
| Financeiro | `POST` `/api/v1/finance/settlements` | Registrar repasse e vincular pedidos |
| Financeiro | `GET` `/api/v1/finance/settlements` | Consultar repasses registrados |

Movimentos `PURCHASE` e `RETURN` adicionam filamento; `CONSUMPTION` e `LOSS` removem. Para `ADJUSTMENT`, informe `direction` como `IN` ou `OUT`. A alteração de saldo e o respectivo movimento são gravados na mesma transação. As transições de pedidos e de produção só aceitam estados válidos; a expedição baixa o estoque de produtos acabados e perdas de impressão baixam o filamento.

Ao cadastrar uma bobina, o custo total de compra informado é registrado automaticamente como despesa da categoria `FILAMENT` no Financeiro (valores acima de zero); editar os dados da bobina não cria outro lançamento. A simulação de preço permite selecionar uma bobina cadastrada e calcula o custo do filamento por kg a partir do preço e do peso inicial da bobina; informe o consumo em gramas para cada peça. O cálculo inclui energia com potência média da impressora em watts, duração em minutos e tarifa em R$/kWh: `potência × minutos × tarifa ÷ 60.000`. Informe a potência média durante a impressão, idealmente medida na tomada, e a tarifa efetiva da conta de luz. Também permite informar o custo de uso/depreciação da impressora por hora, rateado pelo tempo de impressão. Esses custos são apresentados separadamente e incorporados ao custo base e ao preço sugerido. No simulador, use **Salvar valores como padrão** para persistir embalagem, outros custos, tarifa elétrica, custo por hora, comissão, taxa fixa e margem no banco e reaproveitá-los em outros acessos. Bobina, consumo, impressora e tempo continuam específicos de cada simulação.

Os arquivos são gravados no caminho configurado por `FILE_STORAGE_PATH` (volume persistente `file_assets` no Compose), com chave aleatória e checksum SHA-256. Para storage S3 compatível, defina `FILE_STORAGE_PROVIDER=s3` e configure `S3_BUCKET`, `S3_REGION`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` e, se necessário, `S3_ENDPOINT`. O endpoint de metadados lê apenas entradas de metadata do ZIP 3MF e aplica limites de tamanho.

A potência média da impressora (`averagePowerWatts`) é opcional no cadastro e pode ser alterada na tela **Produção → Impressoras**; equipamentos existentes ficam sem valor até serem atualizados. O simulador de preço usa o valor cadastrado na impressora selecionada, junto ao tempo de impressão e à tarifa elétrica informados.

A API persiste webhooks idempotentemente por canal e ID externo e um worker consulta a fila persistida no PostgreSQL, recupera eventos interrompidos e registra falhas para reprocessamento. Eventos `order.created` e `order.approved` com payload normalizado criam/atualizam pedidos e, quando aprovados, criam uma ordem de produção por item; a unicidade por pedido externo e por item de pedido evita duplicação durante reentregas. As variações do catálogo são referenciadas pelo UUID interno.

O payload normalizado contém `externalOrderId`, `source` (`MERCADO_LIVRE` ou `SHOPEE`), `approved`, `items` (cada um com `variationId`, `quantity` e `unitPrice`) e, opcionalmente, nome/referência do cliente, prazo, taxas e frete. As notificações oficiais das plataformas normalmente trazem apenas um identificador e precisam ser enriquecidas consultando suas APIs. OAuth, validação da assinatura oficial, adaptadores para buscar/normalizar pedidos e sincronização de etiquetas ainda dependem das credenciais e configuração de cada loja; por isso, o endpoint permanece autenticado e não deve ser exposto diretamente como callback externo até essa validação ser conectada.

Não há broker nesta etapa: os fluxos implementados são síncronos e transacionais; a inbox de webhook persiste recebimentos para integração posterior, sem consumidor assíncrono ativo.

## Testes

`./mvnw verify` executa os testes unitários e de API com banco H2 em memória, aplica as migrations Flyway, gera o relatório JaCoCo em `target/site/jacoco/` e falha se a cobertura de linhas ficar abaixo de 100%. Para compilar a aplicação Angular: `cd frontend; npm ci; npm run build`.
