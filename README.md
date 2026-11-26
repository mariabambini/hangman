# Jogo de forca (hangman)

Aplicação distribuída de jogo de forca (hangman) *multiplayer* competitivo.

> **Sobre**
>
> OPT021 - Sistemas Distribuídos
>
> Estudantes: Caroline Marques Lau, Gustavo Martins França e Maria Eduarda Bambini
>

## Especificação da arquitetura e protocolo (a atualizar)

### Características de SD
* **Cache (Redis):** 
    Armazenar estados das partidas salvas; 
    Armazenar informações das salas; 
    Armazenar ranking temporário; Evitar consultas constantes ao Postgre.

* **Tolerância a falhas:** Seria possível executar duas instâncias de backend e utilizar o Redis para compartilhar estados. Assim, se uma instância ficar indisponível, os usuários podem reconectar à outra, e recuperar o estado da partida pelo armazenamento compartilhado do Redis.

* **Balanceamento de carga:** Distribuir conexões e requisições de clientes em mais de uma instância; utilizando Nginx, um webserver open source, frequentemente utilizado para balanceamento de carga em servidores.

### Requisitos funcionais
* Cadastro de login de usuários;
* Criar uma sala;
* Entrar em uma sala;
* Listar as salas;
* Iniciar partida;
* Tentar adivinhar letra;
* Atualização em tempo real para os usuários (players);
* Registrar pontuação dos usuários (players);
* Consultar histórico de partidas;
* Exibir ranking.

### Tecnologias
* Front-end: HTML / CSS / Javascript / React;
* Backend: Websockets para comunicação em tempo real;
* Banco de dados: PostgreSQL para armazenar dados dos usuários, partidas e rankings; e Redis para lidas com os estados das salas e sincronização;
* Docker.

### Fluxo principal:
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

* Definir métodos HTTP REST para as operações (dos requisitos funcionais)