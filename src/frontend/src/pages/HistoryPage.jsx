/*
 * Histórico de partidas do usuário autenticado
 * Data última atualização: 12/12/2026
 */

import { useEffect, useState } from 'react'
import { Link as RouterLink } from 'react-router'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Pagination from '@mui/material/Pagination'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { getMatchHistory } from '../api/matches.js'
import { useAuth } from '../auth/AuthContext.js'
import PageWrapper from '../components/PageWrapper.jsx'
import HistoryOutlined from '@mui/icons-material/HistoryOutlined'

const PAGE_SIZE = 5

const RESULT = {
  WON: { label: 'Vitória', color: 'success' },
  LOST: { label: 'Derrota', color: 'error' },
  DRAW: { label: 'Empate', color: 'default' },
}

const END_REASON = {
  WORD_GUESSED: 'Palavra completada',
  ALL_ELIMINATED: 'Todos eliminados',
}

// Card de uma partida com sala, data, palavra, minha pontuação e os participantes
function MatchCard({ match, userId }) {
  const result = RESULT[match.myResult] ?? RESULT.DRAW
  return (
    <Paper variant="outlined" sx={{ p: 2.5, borderColor: 'divider' }}>
      <Stack spacing={1}>
        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
          <Typography variant="h6" component="h2">
            {match.roomName}
          </Typography>
          <Chip label={result.label} color={result.color} />
        </Stack>
        <Typography variant="body2" sx={{ color: 'text.secondary' }}>
          {new Date(match.finishedAt).toLocaleString('pt-BR')} ·{' '}
          {END_REASON[match.endReason] ?? match.endReason}
        </Typography>
        <Typography>
          Palavra: <strong>{match.word}</strong> · Sua pontuação: <strong>{match.myScore}</strong>
        </Typography>
        <Stack spacing={0.25}>
          {match.players.map((player) => (
            <Typography
              key={player.userId}
              variant="body2"
              sx={{ fontWeight: player.userId === userId ? 800 : 400 }}
            >
              {player.username}: {player.score} pts ({RESULT[player.result]?.label ?? player.result}
              )
            </Typography>
          ))}
        </Stack>
      </Stack>
    </Paper>
  )
}

function HistoryPage() {
  const { token, user } = useAuth()
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let cancelled = false
    getMatchHistory(token, { page, size: PAGE_SIZE })
      .then((result) => {
        if (!cancelled) {
          setData(result)
          setError('')
        }
      })
      .catch((e) => {
        if (!cancelled) setError(e.message)
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [token, page, attempt])

  function retry() {
    setLoading(true)
    setError('')
    setAttempt((n) => n + 1)
  }

  function changePage(_event, value) {
    setLoading(true)
    setPage(value - 1)
  }

  let content
  if (loading) {
    content = (
      <Stack sx={{ alignItems: 'center', py: 6 }}>
        <CircularProgress />
      </Stack>
    )
  } else if (error) {
    content = (
      <Alert severity="error" action={<Button onClick={retry}>Tentar de novo</Button>}>
        {error}
      </Alert>
    )
  } else if (!data || data.totalItems === 0) {
    content = (
      <Paper sx={{ p: 4 }}>
        <Stack spacing={2} sx={{ alignItems: 'center', py: 4, textAlign: 'center' }}>
          <HistoryOutlined color="action" sx={{ fontSize: 120 }} />
          <Typography variant="subtitle1">Você ainda não terminou nenhuma partida</Typography>
          <Button component={RouterLink} to="/rooms" variant="contained">
            Ir para as salas
          </Button>
        </Stack>
      </Paper>
    )
  } else {
    content = (
      <Stack spacing={2}>
        {data.items.map((match) => (
          <MatchCard key={match.matchId} match={match} userId={user?.id} />
        ))}
        {data.totalPages > 1 && (
          <Pagination
            count={data.totalPages}
            page={page + 1}
            onChange={changePage}
            sx={{ alignSelf: 'center' }}
          />
        )}
      </Stack>
    )
  }

  return <PageWrapper title="Histórico de partidas">{content}</PageWrapper>
}

export default HistoryPage
