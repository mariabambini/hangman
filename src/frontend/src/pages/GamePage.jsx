/*
 * Página de uma partida em andamento em tempo real
 * Criado em: 12/12/2026
 */

import { Link as RouterLink, useNavigate, useParams } from 'react-router'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useAuth } from '../auth/AuthContext.js'
import GameResult from '../components/game/GameResult.jsx'
import Keyboard from '../components/game/Keyboard.jsx'
import PlayersPanel from '../components/game/PlayersPanel.jsx'
import WordDisplay from '../components/game/WordDisplay.jsx'
import { useGameSocket } from '../ws/useGameSocket.js'
import { useState } from 'react'
import * as roomsApi from '../api/rooms.js'

// Erros do servidor que impedem de ver a sala; os outros (letra repetida etc.) só avisam.
const FATAL_ERRORS = ['NOT_IN_ROOM', 'ROOM_NOT_FOUND']

function GamePage() {
  const { roomId } = useParams()
  const { token, user } = useAuth()
  const navigate = useNavigate()

  const [leaving, setLeaving] = useState(false)

  async function handleLeave() {
    setLeaving(true)
    try {
      await roomsApi.leaveRoom(token, roomId)
    } catch {
      // Fora da sala, segue para a lista.
    }
    navigate('/rooms')
  }

  const { room, result, error, status, guessLetter, clearError } = useGameSocket(roomId, token)

  if (error && FATAL_ERRORS.includes(error.code)) {
    return (
      <Container maxWidth="sm" sx={{ mt: 8 }}>
        <Stack spacing={2}>
          <Alert severity="error">{error.message}</Alert>
          <Button variant="outlined" onClick={() => navigate('/rooms')}>
            Voltar às salas
          </Button>
        </Stack>
      </Container>
    )
  }

  if (!room) {
    return (
      <Container maxWidth="sm" sx={{ mt: 8 }}>
        <Stack spacing={2} sx={{ alignItems: 'center' }}>
          {status === 'failed' ? (
            <Alert severity="error">
              Não foi possível conectar à partida. Recarregue a página.
            </Alert>
          ) : (
            <>
              <CircularProgress />
              <Typography sx={{ color: 'text.secondary' }}>Carregando a partida...</Typography>
            </>
          )}
        </Stack>
      </Container>
    )
  }

  // A sala ainda não tem partida (ex.: quem abriu a URL antes do início).
  if (!room.game) {
    return (
      <Container maxWidth="sm" sx={{ mt: 8 }}>
        <Stack spacing={2}>
          <Alert severity="info">Ainda não há uma partida nesta sala.</Alert>
          <Button component={RouterLink} to={`/rooms/${roomId}/lobby`} variant="contained">
            Ir para a sala de espera
          </Button>
        </Stack>
      </Container>
    )
  }

  const { game } = room
  const me = game.players.find((p) => p.id === user?.id)
  const playing = room.status === 'PLAYING'
  const eliminated = !me || me.lives <= 0
  const canGuess = playing && !eliminated && status === 'open'

  return (
    <Container maxWidth="md" sx={{ py: 4 }}>
      <Stack spacing={3}>
        <Typography variant="h5" component="h1" sx={{ textAlign: 'center' }}>
          {room.name}
        </Typography>

        {status !== 'open' && (
          <Alert severity={status === 'failed' ? 'error' : 'warning'}>
            {status === 'failed'
              ? 'Conexão perdida. Recarregue a página.'
              : 'Reconectando... as atualizações podem atrasar.'}
          </Alert>
        )}
        {error && (
          <Alert severity="warning" onClose={clearError}>
            {error.message}
          </Alert>
        )}

        <Paper sx={{ p: { xs: 2, sm: 4 } }}>
          <Stack spacing={3}>
            <WordDisplay wordState={game.wordState} />
            {playing && eliminated && (
              <Alert severity="info">
                Você foi eliminado. Acompanhe os outros jogadores até o fim da partida.
              </Alert>
            )}
            <Keyboard
              guessedLetters={game.guessedLetters}
              wrongLetters={game.wrongLetters}
              disabled={!canGuess}
              onGuess={guessLetter}
            />
          </Stack>
        </Paper>

        {result && <GameResult result={result} roomId={roomId} userId={user?.id} />}

        <PlayersPanel players={game.players} userId={user?.id} />
        <Button
          variant="outlined"
          color="error"
          onClick={handleLeave}
          loading={leaving}
          sx={{ alignSelf: 'center' }}
        >
          Sair da partida
        </Button>
      </Stack>
    </Container>
  )
}

export default GamePage
