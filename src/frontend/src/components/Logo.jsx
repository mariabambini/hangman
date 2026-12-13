/*
 * Logo do jogo: a palavra HANGMAN em peças, com letras escondidas.
 * Logo gerada por IA (Claude).
 * Data última atualização: 10/12/2026
 */
import Box from '@mui/material/Box'
import Stack from '@mui/material/Stack'

const WORD = 'HANGMAN'
// Posições que aparecem como lacunas, como numa palavra da forca.
const HIDDEN = new Set([1, 5])

// Tamanho das peças (largura, altura, fonte) no celular e em telas maiores.
const SIZES = {
  medium: { width: { xs: 32, sm: 40 }, height: { xs: 40, sm: 48 }, fontSize: { xs: 20, sm: 26 } },
  large: { width: { xs: 36, sm: 52 }, height: { xs: 46, sm: 64 }, fontSize: { xs: 22, sm: 34 } },
}

// Logo: a palavra HANGMAN em "peças", com algumas letras ainda escondidas.
function Logo({ size = 'medium' }) {
  return (
    <Stack direction="row" spacing={0.75} sx={{ justifyContent: 'center' }}>
      {WORD.split('').map((letter, index) => {
        const hidden = HIDDEN.has(index)
        return (
          <Box
            key={index}
            sx={{
              ...SIZES[size],
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              borderRadius: '8px',
              fontWeight: 800,
              color: 'primary.main',
              bgcolor: hidden ? 'transparent' : 'common.white',
              borderBottom: '4px solid',
              borderColor: hidden ? 'common.white' : 'secondary.main',
              boxShadow: hidden ? 'none' : 3,
            }}
          >
            {hidden ? '' : letter}
          </Box>
        )
      })}
    </Stack>
  )
}

export default Logo
