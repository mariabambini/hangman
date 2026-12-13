/*
 * Componente de uma palavra parcialmente descoberta
 * Data última atualização: 12/12/2026
 */

import Box from '@mui/material/Box'
import Stack from '@mui/material/Stack'

function WordDisplay({ wordState }) {
  return (
    <Stack
      direction="row"
      spacing={1}
      sx={{ justifyContent: 'center', flexWrap: 'wrap', rowGap: 1 }}
    >
      {wordState.split('').map((letter, index) => (
        <Box
          key={index}
          sx={{
            width: { xs: 34, sm: 48 },
            height: { xs: 44, sm: 60 },
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: { xs: 22, sm: 32 },
            fontWeight: 800,
            color: 'primary.main',
            borderBottom: '4px solid',
            borderColor: letter === '_' ? 'grey.400' : 'secondary.main',
          }}
        >
          {letter === '_' ? '' : letter}
        </Box>
      ))}
    </Stack>
  )
}

export default WordDisplay
