/*
 * Ranking geral dos jogadores
 * Data última atualização: 12/12/2026
 */

import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableContainer from '@mui/material/TableContainer'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Typography from '@mui/material/Typography'
import { getRanking } from '../api/rankings.js'
import { useAuth } from '../auth/AuthContext.js'
import PageWrapper from '../components/PageWrapper.jsx'
import EmojiEventsOutlined from '@mui/icons-material/EmojiEventsOutlined'

// Quantos jogadores mostrar
const LIMIT = 20

function RankingPage() {
  const { token, user } = useAuth()
  const [entries, setEntries] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let cancelled = false
    getRanking(token, LIMIT)
      .then((data) => {
        if (!cancelled) {
          setEntries(data)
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
  }, [token, attempt])

  function retry() {
    setLoading(true)
    setError('')
    setAttempt((n) => n + 1)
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
  } else if (entries.length === 0) {
    content = (
      <Paper sx={{ p: 4 }}>
        <Stack spacing={2} sx={{ alignItems: 'center', py: 4, textAlign: 'center' }}>
          <EmojiEventsOutlined color="action" sx={{ fontSize: 120 }} />
          <Typography variant="subtitle1">Ninguém terminou uma partida ainda</Typography>
          <Typography variant="body2" color="text.secondary">
            Jogue uma partida para aparecer no ranking.
          </Typography>
        </Stack>
      </Paper>
    )
  } else {
    content = (
      <TableContainer component={Paper}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>#</TableCell>
              <TableCell>Jogador</TableCell>
              <TableCell align="right">Pontos</TableCell>
              <TableCell align="right">Vitórias</TableCell>
              <TableCell align="right">Partidas</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {entries.map((entry) => {
              const isMe = entry.userId === user?.id
              return (
                <TableRow key={entry.userId} selected={isMe}>
                  <TableCell sx={{ fontWeight: 700 }}>{entry.position}</TableCell>
                  <TableCell sx={{ fontWeight: isMe ? 800 : 400 }}>
                    {entry.username}
                    {isMe && ' (você)'}
                  </TableCell>
                  <TableCell align="right">{entry.totalScore}</TableCell>
                  <TableCell align="right">{entry.wins}</TableCell>
                  <TableCell align="right">{entry.matchesPlayed}</TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </TableContainer>
    )
  }

  return <PageWrapper title="Ranking">{content}</PageWrapper>
}

export default RankingPage
