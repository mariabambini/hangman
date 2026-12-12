/*
 * Componente do resultado de uma partida finalizada
 * Criado em: 12/12/2026
 */

import { Link as RouterLink } from 'react-router'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'

const END_REASON = {
  WORD_GUESSED: 'A palavra foi completada.',
  ALL_ELIMINATED: 'Todos os jogadores foram eliminados.',
}

function GameResult({ result, roomId, userId }) {
  const winner = result.scores.find((s) => s.playerId === result.winnerId)

  let headline = 'Empate: ninguém venceu sozinho.'
  if (winner) {
    headline = winner.playerId === userId ? 'Você venceu!' : `${winner.username} venceu!`
  }

  return (
    <Paper sx={{ p: 3, borderLeft: '5px solid', borderColor: 'secondary.main' }}>
      <Stack spacing={2} sx={{ alignItems: 'center', textAlign: 'center' }}>
        <Typography variant="h5" component="h2">
          {headline}
        </Typography>
        <Typography>
          A palavra era <strong>{result.word}</strong>.
        </Typography>
        {result.endReason && (
          <Typography variant="body2" sx={{ color: 'text.secondary' }}>
            {END_REASON[result.endReason] ?? result.endReason}
          </Typography>
        )}
        <Stack spacing={0.5}>
          {result.scores.map((s) => (
            <Typography key={s.playerId} sx={{ fontWeight: s.playerId === userId ? 800 : 400 }}>
              {s.username}: {s.score} pts{s.left && ' (saiu)'}
            </Typography>
          ))}
        </Stack>
        <Stack direction="row" spacing={2}>
          <Button component={RouterLink} to={`/rooms/${roomId}/lobby`} variant="contained">
            Voltar à sala
          </Button>
          <Button component={RouterLink} to="/ranking" variant="outlined">
            Ver ranking
          </Button>
        </Stack>
      </Stack>
    </Paper>
  )
}

export default GameResult
