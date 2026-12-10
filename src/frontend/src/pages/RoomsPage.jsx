/*
 * Lista de salas (protegida).
 * Criado em: 10/12/2026
 */
import { useNavigate } from 'react-router'
import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import { useAuth } from '../auth/AuthContext.js'

function RoomsPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/')
  }

  if (!user) {
    return (
      <Stack sx={{ alignItems: 'center', mt: 10 }}>
        <CircularProgress />
      </Stack>
    )
  }

  return (
    <Container maxWidth="sm" sx={{ mt: 8 }}>
      <Paper sx={{ p: 4 }}>
        <Stack spacing={2}>
          <Typography variant="h5" component="h1">
            Olá, {user.username}!
          </Typography>
          <Typography sx={{ color: 'text.secondary' }}>
            A lista de salas vai aparecer aqui.
          </Typography>
          <Button variant="outlined" onClick={handleLogout}>
            Sair
          </Button>
        </Stack>
      </Paper>
    </Container>
  )
}

export default RoomsPage
