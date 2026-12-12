/*
 * Página de uma partida em andamento em tempo real
 * Criado em: 12/12/2026
 */

import { useState } from 'react'
import { Link as RouterLink, useNavigate, useParams } from 'react-router'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import * as roomsApi from '../api/rooms.js'
import { useAuth } from '../auth/AuthContext.js'
import GameResult from '../components/game/GameResult.jsx'
import Keyboard from '../components/game/Keyboard.jsx'
import PageWrapper from '../components/PageWrapper.jsx'
import PlayersPanel from '../components/game/PlayersPanel.jsx'
import WordDisplay from '../components/game/WordDisplay.jsx'
import { useGameSocket } from '../ws/useGameSocket.js'

// Erros do servidor que impedem de ver a sala
const FATAL_ERRORS = ['NOT_IN_ROOM', 'ROOM_NOT_FOUND']

function GamePage() {
  const { roomId } = useParams()
  const { token, user } = useAuth()
  const navigate = useNavigate()
  const [leaving, setLeaving] = useState(false)
  const { room, result, error, status, guessLetter, clearError } = useGameSocket(roomId, token)

  async function handleLeave() {
    setLeaving(true)
    try {
      await roomsApi.leaveRoom(token, roomId)
    } catch {
      // Já fora da sala, segue para a lista.
    }
    navigate('/rooms')
  }

  if (error && FATAL_ERRORS.includes(error.code)) {
    return (
      <PageWrapper title="Partida" maxWidth="sm">
        <Stack spacing={2}>
          <Alert severity="error">{error.message}</Alert>
          <Button variant="outlined" onClick={() => navigate('/rooms')}>
            Voltar às salas
          </Button>
        </Stack>
      </PageWrapper>
    )
  }

  if (!room) {
    return (
      <PageWrapper title="Partida" maxWidth="sm">
        <Paper sx={{ p: 5 }}>
          <Stack spacing={2} sx={{ alignItems: 'center' }}>
            {status === 'failed' ? (
              <Alert severity="error">
                Não foi possível conectar à partida. Recarregue a página.
              </Alert>
            ) : (
              <>
                <CircularProgress />
                <Typography color="text.secondary">Carregando a partida…</Typography>
              </>
            )}
          </Stack>
        </Paper>
      </PageWrapper>
    )
  }

  // A sala ainda não tem partida (ex. quem abriu a URL antes do início)
  if (!room.game) {
    return (
      <PageWrapper title={room.name} maxWidth="sm">
        <Stack spacing={2}>
          <Alert severity="info">Ainda não há uma partida nesta sala.</Alert>
          <Button component={RouterLink} to={`/rooms/${roomId}/lobby`} variant="contained">
            Ir para a sala de espera
          </Button>
        </Stack>
      </PageWrapper>
    )
  }

  const { game } = room
  const me = game.players.find((p) => p.id === user?.id)
  const playing = room.status === 'PLAYING'
  const eliminated = !me || me.lives <= 0
  const canGuess = playing && !eliminated && status === 'open'

  return (
    <PageWrapper title={room.name} maxWidth="md">
      <Stack spacing={2.5}>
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

        <Paper sx={{ p: { xs: 2.5, sm: 4 }, borderLeft: '5px solid', borderColor: 'primary.main' }}>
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

        <Paper sx={{ p: { xs: 2.5, sm: 3 } }}>
          <Stack spacing={2}>
            <Typography variant="h6" component="h2">
              Participantes
            </Typography>
            <PlayersPanel players={game.players} userId={user?.id} />
          </Stack>
        </Paper>

        <Button
          variant="outlined"
          color="error"
          onClick={handleLeave}
          loading={leaving}
          sx={{ alignSelf: 'flex-start' }}
        >
          Sair da partida
        </Button>
      </Stack>
    </PageWrapper>
  )
}

export default GamePage
