/*
 * Wrapper para as páginas internas, com título e links de navegação
 * Criado em: 12/12/2026
 */

import { Link as RouterLink } from 'react-router'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'

function PageWrapper({ title, children }) {
  return (
    <Container maxWidth="md" sx={{ py: 4 }}>
      <Stack
        direction="row"
        sx={{
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: 1,
          mb: 3,
        }}
      >
        <Typography variant="h4" component="h1">
          {title}
        </Typography>

        <Stack direction="row" spacing={1}>
          <Button component={RouterLink} to="/">
            Início
          </Button>

          <Button component={RouterLink} to="/rooms">
            Salas
          </Button>

          <Button component={RouterLink} to="/ranking">
            Ranking
          </Button>

          <Button component={RouterLink} to="/history">
            Histórico
          </Button>
        </Stack>
      </Stack>
      {children}
    </Container>
  )
}

export default PageWrapper
