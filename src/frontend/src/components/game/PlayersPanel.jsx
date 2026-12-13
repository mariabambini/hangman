/*
 * Componente com articipantes da partida com pontuação e vidas
 * Data última atualização: 12/12/2026
 */

import Chip from '@mui/material/Chip'
import Favorite from '@mui/icons-material/Favorite'
import FavoriteBorder from '@mui/icons-material/FavoriteBorder'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'

// O payload não traz as vidas iniciais; é o valor padrão do backend (hangman.game.initial-lives).
export const MAX_LIVES = 6

function Lives({ lives }) {
  return (
    <Stack direction="row" aria-label={`${lives} vidas`}>
      {Array.from({ length: MAX_LIVES }, (_, i) =>
        i < lives ? (
          <Favorite key={i} fontSize="small" color="error" />
        ) : (
          <FavoriteBorder key={i} fontSize="small" sx={{ color: 'grey.400' }} />
        ),
      )}
    </Stack>
  )
}

function PlayersPanel({ players, userId }) {
  return (
    <Stack spacing={1}>
      {players.map((player) => (
        <Paper
          key={player.id}
          variant="outlined"
          sx={{
            p: 1.5,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 1,
            flexWrap: 'wrap',
            bgcolor: '#fffaf7',
            borderColor: player.id === userId ? 'primary.main' : 'rgba(168,50,28,0.2)',
          }}
        >
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
            <Typography sx={{ fontWeight: player.id === userId ? 800 : 600 }}>
              {player.username}
              {player.id === userId && ' (você)'}
            </Typography>
            {player.left ? (
              <Chip label="saiu" size="small" />
            ) : (
              player.lives <= 0 && <Chip label="eliminado" size="small" color="error" />
            )}
          </Stack>
          <Stack direction="row" spacing={2} sx={{ alignItems: 'center' }}>
            <Lives lives={player.lives} />
            <Typography sx={{ fontWeight: 800, minWidth: 64, textAlign: 'right' }}>
              {player.score} pts
            </Typography>
          </Stack>
        </Paper>
      ))}
    </Stack>
  )
}

export default PlayersPanel
