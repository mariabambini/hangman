# Jogo de forca (hangman)

```
 _   _      _      _   _    ____   __  __      _      _   _
| | | |    / \    | \ | |  / ___| |  \/  |    / \    | \ | |
| |_| |   / _ \   |  \| | | |  _  | |\/| |   / _ \   |  \| |
|  _  |  / ___ \  | |\  | | |_| | | |  | |  / ___ \  | |\  |
| | | | /_/   \_\ |_| \_|  \____| |_|  |_| /_/   \_\ |_| \_|
|_| |_|
```

Aplicação distribuída de jogo de forca (hangman) *multiplayer* competitivo, na qual jogadores podem criar e entrar em salas, participar de partidas em tempo real, acumular pontuação e consultar rankings e histórico de partidas.

> **Sobre**
>
> OPT021 - Sistemas Distribuídos
>
> Estudantes: Caroline Marques Lau, Gustavo Martins França e Maria Eduarda Bambini
>

## Arquitetura do sistema

O sistema foi desenvolvido seguindo uma arquitetura cliente-servidor distribuída, composta por uma aplicação frontend, múltiplas instâncias do backend e serviços de persistência e compartilhamento de estado.

A comunicação entre frontend e backend é realizada por meio de dois mecanismos:

* HTTP/REST: utilizado para operações como autenticação, criação e listagem de salas, consulta de histórico e ranking;
* WebSocket: utilizado para comunicação em tempo real durante as partidas, principalmente para envio de tentativas e atualização do estado da partida.

O backend pode ser executado em múltiplas instâncias, utilizando Redis para compartilhar o estado das salas e permitir a comunicação entre as instâncias, enquanto o PostgreSQL é responsável pela persistência dos dados. 

A Tabela abaixo resume os serviços implementados.

| Serviço | Função |
|:---|:---|
| Backend com Spring Boot, replicado | API REST e WebSocket. |
| Redis | Estado das salas e partidas em andamento e canal Pub/Sub utilizado pelas réplicas do backend. |
| PostgreSQL | Dados permanentes, como usuários, partidas finalizadas, resultados e pontuação acumulada. |
| Nginx | Ponto único de entrada ao backend. Repassa mensagens enviadas aos endpoints `/api` e `/ws` às réplicas do backend e distribui as conexões entre elas. |

A arquitetura completa está ilustrada na Figura abaixo.

![Arquitetura do sistema distribuído de Jogo da Forca](docs/assets/hangman_architecture_sm.drawio.png)   

## Estrutura do projeto
```
hangman/
├── src/
│    ├── backend/            # API REST e WebSocket (Spring Boot)
|    ├── frontend/           # Interface web (React + Vite)
│    └── scripts/            # Geração de palavras para as partidas
├── docs/
│    ├── assets/
|    └── wordlist-sources.md/ 
├── docker-compose.yml       # PostgreSQL, Redis, backend e Nginx
├── .env.example             # Modelo das variáveis de ambiente
└── README.md
```

### Endpoints REST

| Método | Rota | Descrição | Sucesso |
|:---|:---|:---|:---|
| POST | `/api/auth/register` | Cadastra usuário | 201 + `{token, userId, username}` |
| POST | `/api/auth/login` | Autentica um usuário | 200 + `{token, userId, username}` |
| GET | `/api/users/me` | Dados do usuário autenticado | 200 + `{id, username, createdAt}` |
| POST | `/api/rooms` | Cria sala e insere o criador nela | 201 + instância de uma sala |
| GET | `/api/rooms` | Lista salas que aceitam jogadores | 200 + lista de salas |
| GET | `/api/rooms/{roomId}` | Detalhes de uma sala | 200 + instância de uma sala |
| POST | `/api/rooms/{roomId}/join` | Entra em numa sala | 200 + instância de uma sala |
| POST | `/api/rooms/{roomId}/leave` | Sai de uma sala | 200 + `{deleted, room}` |
| POST | `/api/rooms/{roomId}/start` | Inicia uma partida | 200 + `{roomId, roomStatus, match}` |
| GET | `/api/users/me/matches?page=0&size=k` | Histórico de partidas finalizadas (`k` de 1 a 100) | 200 + `{items, page, size, totalItems, totalPages}` |
| GET | `/api/rankings?limit=k` | Ranking por pontuação total (`k` de 1 a 100) | 200 + lista de partidas ordenadas por ranking |
| GET | `/api/rooms/current` | Sala em que o usuário está agora | 200 + instância de uma sala; 204 se não está em nenhuma |

- Uma sala têm o formato `{id, name, ownerId, status, maxPlayers, participantCount, createdAt, participants: [{id, username}]}`.

- Todas as rotas (exceto `/api/auth/*`) exigem `Authorization: Bearer <token>`.

- Erros têm o formato `{"message": "..."}`, com os seguintes status possíveis: 400 (parâmetro ausente/inválido), 401 (token ausente/inválido; credenciais erradas), 404 (sala inexistente) ou 409 (regra de negócio violada).

- Valores fora do intervalo de `page`, `size` e `limit` são ajustados. Valores de tipo errado (como `limit=string`) retornam 400.

### Eventos WebSocket

| Evento | Direção |
|:---|:---|
| `JOIN_ROOM` | cliente -> servidor |
| `LETTER_GUESSED` | cliente -> servidor |
| `LEAVE_ROOM` | cliente -> servidor |
| `ROOM_STATE` | servidor -> cliente |
| `PLAYER_JOINED`, `PLAYER_LEFT` | servidor -> cliente | 
| `GAME_STARTED` | servidor -> cliente |
| `LETTER_GUESSED` | servidor -> cliente |
| `GAME_FINISHED` | servidor -> cliente | 
| `ERROR` | servidor -> cliente | 

- Um endpoint tem o formato `ws://localhost/ws?token=<TOKEN_JWT>`.

- Um jogador entra em uma sala via `/join`, e depois envia `JOIN_ROOM` para receber os eventos. 

- Todas as mensagens têm o formato `{type, roomId, requestId?, payload}`. 

- Todo evento de sala tem um número de sequência `seq` em seu `payload`. O cliente ignora eventos com `seq` menor ou igual ao último recebido, e se receber um `seq` de valor inesperado, envia `JOIN_ROOM` novamente para receber um `ROOM_STATE` novo.

- Códigos possíveis de `ERROR`:
    - `INVALID_MESSAGE`
    - `UNKNOWN_TYPE`
    - `INVALID_LETTER`
    - `ROOM_NOT_FOUND`
    - `NOT_IN_ROOM`
    - `GAME_NOT_IN_PROGRESS`
    - `PLAYER_ELIMINATED`
    - `LETTER_ALREADY_GUESSED`
    - `INTERNAL_ERROR`

### Estado no Redis

| Chave | Tipo | Conteúdo |
|:---|:---|:---|
| `room:{roomId}` | Hash | `name`, `status`, `creatorId`, `maxPlayers`, `createdAt`, `seq`, `currentMatchId` |
| `room:{roomId}:players` | Hash | map de `userId` para `username` |
| `room:{roomId}:match:{matchId}` | Hash | `matchId`, `word`, `wordState`, `guessed`, `startedAt`, `startedBy`, `endReason` e `finishedAt`; por jogador `name:`, `score:`, `lives:`, `left:{userId}` |
| `room:{roomId}:matches` | List | ids das partidas da sala |
| `user:{userId}:room` | String | sala em que o usuário se encontra  |
| `rooms:index` | Sorted Set | ids de todas as salas cadastradas |
| `events:room:{roomId}` | Pub/Sub | eventos da sala |

- As chaves da sala expiram após 30 min sem atividade. O prazo é renovado a cada ação.

- Create, join, leave, start, guess e snapshot são scripts Lua (`resources/redis/*.lua`), executados de forma atômica pelo Redis.

- A palavra só é revelada aos clientes quando a partida termina.

### Relações no PostgreSQL

#### `users`
Usuários cadastrados.

| Coluna | Tipo | Regras |
| :--- | :--- | :--- |
| `id` | `uuid` | PK |
| `username` | `varchar(50)` | obrigatório, único |
| `password_hash` | `varchar(255)` | obrigatório |
| `created_at` | `timestamptz` | obrigatório |

#### `rooms`
Salas que já tiveram partidas finalizadas.

| Coluna | Tipo | Regras |
| :--- | :--- | :--- |
| `id` | `uuid` | PK |
| `name` | `varchar(100)` | obrigatório |
| `created_by` | `uuid` | obrigatório, FK em `users.id` |
| `created_at` | `timestamptz` | obrigatório |

#### `matches`
Partidas finalizadas.

| Coluna | Tipo | Regras |
| :--- | :--- | :--- |
| `id` | `uuid` | PK |
| `room_id` | `uuid` | obrigatório, FK em `rooms.id` |
| `word` | `varchar(50)` | obrigatório |
| `end_reason` | `varchar(20)` | obrigatório, pode assumir somente os valores `WORD_GUESSED` ou `ALL_ELIMINATED` |
| `started_by` | `uuid` | obrigatório, FK em `users.id` |
| `started_at` | `timestamptz` | obrigatório |
| `finished_at` | `timestamptz` | obrigatório, `finished_at >= started_at` |

#### `match_players`
Participação de cada jogador em cada partida.

| Coluna | Tipo | Regras |
| :--- | :--- | :--- |
| `match_id` | `uuid` | PK, FK em `matches.id` |
| `user_id` | `uuid` | PK, FK em `users.id` |
| `score` | `integer` | obrigatório, `0` por padrão |
| `lives_remaining` | `integer` | obrigatório, deve ser maior ou igual à `0` |
| `result` | `varchar(10)` | obrigatório, pode assumir somente os valores `WON`, `LOST` ou `DRAW` |

#### `user_scores`
Pontuação acumulada de um usuário considerando todas as partidas.

| Coluna | Tipo | Regras |
| :--- | :--- | :--- |
| `user_id` | `uuid` | PK, FK em `users.id` |
| `total_score` | `bigint` | obrigatório, padrão `0` |
| `matches_played` | `integer` | obrigatório, padrão `0` |
| `wins` | `integer` | obrigatório, padrão `0` |
| `updated_at` | `timestamptz` | obrigatório |

- Uma partida é persistida quando termina, em uma única transação. São persistidas a sala, a partida, os participantes e a pontuação acumulada de cada partipante.


## Como executar

### Pré-requisitos
* Docker e Docker Compose;

### Variáveis de ambiente
Copie o arquivo de exemplo e ajuste os valores, se necessário:

```bash
cp .env.example .env
```

| Variável | Descrição | Padrão |
|:---|:---|:---|
| `POSTGRES_DB` | Nome do banco de dados | `hangman` |
| `POSTGRES_USER` | Usuário do banco | `hangman` |
| `POSTGRES_PASSWORD` | Senha do banco | `hangman` |
| `POSTGRES_PORT` | Porta do PostgreSQL na máquina local | `5433` |
| `JWT_SECRET` | Chave de assinatura dos tokens JWT (mínimo 32 caracteres; a mesma em todas as instâncias do backend) | valor de desenvolvimento |
| `JWT_EXPIRATION` | Validade do token em milissegundos | `86400000` (24 h) |
| `HTTP_PORT` | Porta do Nginx na máquina local (execução com Docker) | `80` |
| `BACKEND_REPLICAS` | Quantidade de instâncias do backend (execução com Docker) | `3` |

Para gerar um valor para o `JWT_SECRET`:

```bash
openssl rand -base64 48
```

### Docker

Na raiz do projeto, execute o comando abaixo para subir o PostgreSQL, Redis, as réplicas do backend e o Nginx com o frontend.

```bash
docker compose up --build -d
docker compose ps   # aguarde todos os serviços aparecerem como "healthy"
```

É possível alterar a quantidade de réplicas do backend com os comandos abaixo.

```bash
docker compose logs -f backend             # logs de todas as réplicas do backend
docker compose up -d --scale backend=5     # muda a quantidade de réplicas sem editar o .env
docker compose exec nginx nginx -s reload
```

### NPM

Execute os comandos abaixo.

```bash
cd src/frontend
npm install
npm run dev
```

Acesse `http://localhost:5173` em duas ou mais sessões de navegador. Por exemplo, com o navegador Firefox, acesse em uma nova janela e em uma nova janela privativa; acesse uma nova janela em um navegador integrado na IDE VsCode; acesse uma nova janela no navegador Brave.

## Requisitos funcionais
* Cadastro e login de usuários;
* Criar uma sala;
* Entrar em uma sala;
* Listar as salas;
* Iniciar partida;
* Tentar adivinhar letra;
* Atualização em tempo real para os usuários (players);
* Registrar pontuação dos usuários (players);
* Consultar histórico de partidas;
* Exibir ranking.

## Características de SD
* **Estado compartilhado e cache (Redis):** É armazenado o estado das salas e das partidas em andamento utilizando o Redis, evitando consultas constantes ao PostgreSQL durante o jogo e permitindo que qualquer réplica do backend atenda qualquer jogador.

* **Tolerância a falhas:** O backend é executado em múltiplas instâncias sem estado em memória. Se uma instância se tornar indisponível, os jogadores se reconectam a outra réplica pelo Nginx e recuperam o estado atual da partida via `ROOM_STATE` a partir do Redis. Além disso, caso o PostgreSQL esteja indisponível ao final de uma partida, o evento `GAME_FINISHED` ainda é entregue aos jogadores e a falha de gravação é registrada em log.

* **Balanceamento de carga:** O Nginx atua como ponto de entrada único e distribui requisições HTTP e conexões WebSocket entre as réplicas do backend.

* **Comunicação em tempo real:** As atualizações da partida são enviadas via WebSocket. Como jogadores de uma mesma sala podem estar conectados em réplicas diferentes, os eventos são publicados no Redis Pub/Sub (`events:room:{roomId}`) para entrega simultânea a todas as instâncias.

* **Concorrência:** Todas as transições de estado (criar, entrar, sair, iniciar e chutar letra) são executadas por scripts Lua atômicos no Redis, evitando condições de corrida quando vários jogadores enviam jogadas simultaneamente.

## Tecnologias
* Front-end: HTML / CSS / JavaScript / React 19, com Vite;
* Backend: Java 25 com Spring Boot 4.2;
* Comunicação: HTTP/REST e WebSocket;
* Banco de dados: PostgreSQL 17 para armazenar dados dos usuários, partidas e rankings; 
* Cache e estado compartilhado: Redis 7 para lidar com os estados das salas e sincronização;
* Balanceamento de carga: Nginx;
* Docker.

## Fluxo principal
1. O jogador A tenta a letra `P` enviando pelo WebSocket:

```json
{
  "type": "LETTER_GUESSED",
  "roomId": "c9e6679-7425-40de-944b-e07fc1f90",
  "payload": {
    "letter": "P"
  }
}
```

2. A réplica do backend que recebeu a mensagem executa o script `guess.lua` no Redis, que valida a jogada e atualiza atomicamente o hash `room:{roomId}:match:{matchId}`.

3. A réplica do backend publica o evento resultante no canal Pub/Sub `events:room:{roomId}`.

4. Todas as réplicas inscritas naquele canal encaminham a atualização via WebSocket aos jogadores conectados na sala:

```json
{
  "type": "LETTER_GUESSED",
  "roomId": "7e-944b-e07fc1f90ae7c9e6679-7425-40d",
  "payload": {
    "playerId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
    "letter": "P",
    "correct": true,
    "wordState": "_APO",
    "guessedLetters": ["A", "O", "P"],
    "score": 10,
    "lives": 6,
    "eliminated": false,
    "seq": 5
  }
}
```

5. Quando a palavra é completada (`WORD_GUESSED`) ou todos os jogadores perdem suas vidas (`ALL_ELIMINATED`), o backend publica um evento `GAME_FINISHED` e persiste o resultado no PostgreSQL.

## Limitações Conhecidas

- Se um jogador fechar a aba da partida, ele não é removido da sala, apenas quando ela for terminada.
