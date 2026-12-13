/*
 * Atualiza o estado do jogo na página da partida
 * Data última atualização: 12/12/2026
 */

export const initialState = { room: null, result: null, error: null }

// Maior pontuação primeiro, depois username
function sortPlayers(players) {
  return [...players].sort((a, b) => b.score - a.score || a.username.localeCompare(b.username))
}

// Converte o payload no formato usado pela página
function fromRoomState(p) {
  const game = p.game
    ? {
        matchId: p.game.matchId,
        wordState: p.game.wordState ?? '',
        guessedLetters: p.game.guessedLetters,
        wrongLetters: p.game.wrongLetters,
        word: p.game.word,
        players: sortPlayers(p.game.players),
      }
    : null
  return {
    name: p.roomName,
    status: p.status,
    ownerId: p.creatorId,
    maxPlayers: p.maxPlayers,
    players: p.players.map((player) => ({ id: player.id, username: player.username })),
    game,
  }
}

// Resultado a partir de um jogo terminado
function resultFromGame(game) {
  return {
    word: game.word,
    endReason: null,
    winnerId: null,
    scores: game.players.map((p) => ({
      playerId: p.id,
      username: p.username,
      score: p.score,
      left: p.left,
    })),
  }
}

export function gameReducer(state, action) {
  const room = state.room

  switch (action.type) {
    case 'ROOM_STATE':
    case 'GAME_STARTED': {
      const next = fromRoomState(action.payload)
      const finished = next.status === 'FINISHED' && next.game?.word
      return {
        error: null,
        room: next,
        result: finished ? (state.result ?? resultFromGame(next.game)) : null,
      }
    }

    case 'PLAYER_JOINED': {
      if (!room) return state
      const joined = action.payload.player
      if (room.players.some((p) => p.id === joined.id)) return state
      const players = [...room.players, { id: joined.id, username: joined.username }]
      return { ...state, room: { ...room, players } }
    }

    case 'PLAYER_LEFT': {
      if (!room) return state
      const { playerId, creatorId } = action.payload
      const game = room.game && {
        ...room.game,
        // Quem sai mantém seus pontos
        players: room.game.players.map((p) =>
          p.id === playerId ? { ...p, lives: 0, left: true } : p,
        ),
      }
      return {
        ...state,
        room: {
          ...room,
          players: room.players.filter((p) => p.id !== playerId),
          ownerId: creatorId ?? room.ownerId,
          game,
        },
      }
    }

    case 'LETTER_GUESSED': {
      if (!room?.game) return state
      const p = action.payload
      const wrongLetters =
        p.correct || room.game.wrongLetters.includes(p.letter)
          ? room.game.wrongLetters
          : [...room.game.wrongLetters, p.letter]
      const players = sortPlayers(
        room.game.players.map((player) =>
          player.id === p.playerId ? { ...player, score: p.score, lives: p.lives } : player,
        ),
      )
      const game = {
        ...room.game,
        wordState: p.wordState,
        guessedLetters: p.guessedLetters,
        wrongLetters,
        players,
      }
      return { ...state, room: { ...room, game } }
    }

    case 'GAME_FINISHED': {
      if (!room?.game) return state
      const p = action.payload
      const players = sortPlayers(
        room.game.players.map((player) => {
          const final = p.scores.find((s) => s.playerId === player.id)
          return final ? { ...player, score: final.score } : player
        }),
      )
      return {
        ...state,
        room: {
          ...room,
          status: 'FINISHED',
          game: { ...room.game, word: p.word, wordState: p.word, players },
        },
        result: {
          word: p.word,
          endReason: p.endReason,
          winnerId: p.winnerId,
          scores: p.scores,
        },
      }
    }

    case 'ERROR':
      return { ...state, error: action.payload }

    case 'CLEAR_ERROR':
      return { ...state, error: null }

    default:
      return state
  }
}
