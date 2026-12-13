/*
 * Teclado A-Z
 * Data última atualização: 12/12/2026
 */

import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'

const LETTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('')

function Keyboard({ guessedLetters, wrongLetters, disabled, onGuess }) {
  return (
    <Stack direction="row" sx={{ justifyContent: 'center', flexWrap: 'wrap', gap: 1 }}>
      {LETTERS.map((letter) => {
        const guessed = guessedLetters.includes(letter)
        const wrong = wrongLetters.includes(letter)
        return (
          <Button
            key={letter}
            variant={guessed ? 'contained' : 'outlined'}
            color={wrong ? 'error' : guessed ? 'success' : 'primary'}
            disabled={disabled || guessed}
            onClick={() => onGuess(letter)}
            sx={{
              minWidth: 44,
              px: 0,
              '&.Mui-disabled': guessed
                ? {
                    bgcolor: wrong ? 'error.main' : 'success.main',
                    color: 'common.white',
                    opacity: 0.6,
                  }
                : {},
            }}
          >
            {letter}
          </Button>
        )
      })}
    </Stack>
  )
}

export default Keyboard
