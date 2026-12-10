# Jogo de forca (hangman)

```
 _   _    _        _   _    ____   __  __    _        _   _
| | | |  / \      | \ | |  / ___| |  \/  |  / \      | \ | |
| |_| | / _ \     |  \| | | |  _  | |\/| | / _ \     |  \| |
|  _  | / ___ \   | |\  | | |_| | | |  | | / ___ \   | |\  |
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

O sistema será desenvolvido seguindo uma arquitetura cliente-servidor distribuída, composta por uma aplicação frontend, múltiplas instâncias do backend e serviços de persistência e compartilhamento de estado.

A comunicação entre frontend e backend será realizada por meio de dois mecanismos:

* HTTP/REST: utilizado para operações como autenticação, criação e listagem de salas, consulta de histórico e ranking;
* WebSocket: utilizado para comunicação em tempo real durante as partidas, principalmente para envio de tentativas e atualização do estado da partida.

O backend poderá ser executado em múltiplas instâncias, utilizando Redis para compartilhar o estado das salas e permitir a comunicação entre as instâncias, enquanto o PostgreSQL será responsável pela persistência dos dados. Verifique conforme a figura abaixo.

![Arquitetura do sistema distribuído de Jogo da Forca](docs/assets/hangman_architecture_sm.drawio.png)   

## Estrutura do projeto
```
hangman/
├── src/
│    ├── backend/            # API REST e WebSocket (Spring Boot)
│    └── frontend/           # Interface web (React + Vite)
├── docs/
│    └── assets/
├── docker-compose.yml       # PostgreSQL, Redis, backend e Nginx
├── .env.example             # Modelo das variáveis de ambiente
└── README.md
```

## Como executar

### Pré-requisitos
* Docker e Docker Compose;
* Para o desenvolvimento local (passo 3): Java 25, Node.js 24 e npm.

### 1. Variáveis de ambiente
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

> O PostgreSQL utiliza a porta `5433` na máquina local para não entrar em conflito com uma instalação local do PostgreSQL, que normalmente ocupa a `5432`. Dentro do container, a porta continua sendo `5432`.

### 2. Executar tudo com Docker
Na raiz do projeto, um comando sobe o sistema inteiro: PostgreSQL, Redis, as réplicas do backend e o Nginx com o frontend.

```bash
docker compose up --build -d
docker compose ps   # aguarde todos os serviços aparecerem como "healthy"
```

Acesse `http://localhost`. O Nginx é o único ponto de entrada: ele entrega o frontend e repassa as requisições de `/api` para as réplicas do backend, que não ficam acessíveis diretamente.

```bash
docker compose logs -f backend             # logs de todas as réplicas do backend
docker compose up -d --scale backend=5     # muda a quantidade de réplicas sem editar o .env
```

### 3. Desenvolvimento local
Para desenvolver, é mais rápido rodar o backend e o frontend fora do Docker, que recarregam a cada alteração. Nesse caso, o Docker sobe só o banco e o cache.

#### Banco de dados e cache
```bash
docker compose up -d postgres redis
docker compose ps   # o postgres deve aparecer como "healthy"
```

#### Backend
```bash
cd src/backend
./mvnw spring-boot:run
```

O backend fica disponível em `http://localhost:8080`. Para verificar se ele está conectado ao PostgreSQL e ao Redis:

```bash
curl localhost:8080/actuator/health
# {"status":"UP"}
```

> O backend não lê o arquivo `.env` automaticamente. Se os valores do `.env` forem diferentes dos padrões, carregue-os antes de executar:
> ```bash
> set -a; source ../../.env; set +a
> ./mvnw spring-boot:run
> ```

#### Frontend
```bash
cd src/frontend
npm install
npm run dev
```

O frontend fica disponível em `http://localhost:5173`. Em desenvolvimento, o Vite repassa as requisições para `/api` ao backend em `localhost:8080`, então o backend precisa estar rodando.

#### Formatação e lint
O `npm install` também ativa um hook de *pre-commit* (Husky + lint-staged). A cada `git commit`, os arquivos do frontend que estão no commit são formatados pelo Prettier e verificados pelo ESLint. Se sobrar algum erro de lint, o commit é cancelado e o erro aparece no terminal.

Para formatar ou verificar o projeto inteiro manualmente:

```bash
npm run format   # formata com o Prettier
npm run lint     # verifica com o ESLint
```

### Encerrar
```bash
docker compose down      # para os containers e mantém os dados
docker compose down -v   # para os containers e apaga os dados do banco
```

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
* **Cache (Redis):** 
    Armazenar estados das partidas salvas; 
    Armazenar informações das salas; 
    Armazenar ranking temporário; Evitar consultas constantes ao Postgre.

* **Tolerância a falhas:** Seria possível executar duas instâncias de backend e utilizar o Redis para compartilhar estados. Assim, se uma instância ficar indisponível, os usuários podem reconectar à outra, e recuperar o estado da partida pelo armazenamento compartilhado do Redis.

* **Balanceamento de carga:** Distribuir conexões e requisições de clientes em mais de uma instância; utilizando Nginx, um webserver open source, frequentemente utilizado para balanceamento de carga em servidores.

* **Comunicação em tempo real**: O WebSocket permitirá que o servidor envie atualizações aos jogadores sem que os clientes precisem realizar consultas repetidas ao servidor.

* **Concorrência**: Como vários jogadores podem realizar tentativas simultaneamente, o backend deverá controlar o acesso e a atualização do estado compartilhado da partida, evitando inconsistências entre as operações concorrentes.

## Tecnologias
* Front-end: HTML / CSS / JavaScript / React 19, com Vite;
* Backend: Java 25 com Spring Boot 4.2;
* Comunicação: HTTP/REST e WebSocket;
* Banco de dados: PostgreSQL 17 para armazenar dados dos usuários, partidas e rankings; 
* Cache e estado compartilhado: Redis 7 para lidar com os estados das salas e sincronização;
* Balanceamento de carga: Nginx;
* Docker.

## Fluxo principal:
1. Jogador A tenta a letra P
2. O servidor recebe a tentativa:

```json
{
    "type": "LETTER_GUESSED",
    "roomId": "2349834a03rj2093f",
    "roomName": "Animals",
    "letter": "P",
    "correct": true,
    "wordState": "_A_O",
}
```
3. O servidor verifica se a letra existe na palavra
4. O estado da partida é atualizado
5. Todos os jogadores recebem a atualização simultaneamente (Redis):

```jsx
room:2349834a03rj2093f
	status: PLAYING
	word: SAPO
	guessedLetters: [A, O]
    missingLetters: [S, P]
	players: [user1, user2, user3]
```