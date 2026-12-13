/*
 * Tela inicial: apresenta o jogo e leva ao login ou ao cadastro,
 * ou, para quem está logado, às salas.
 * Data última atualização: 10/12/2026
 */
import { Link as RouterLink } from 'react-router'
import Box from '@mui/material/Box'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import Button from '@mui/material/Button'
import Logo from '../components/Logo.jsx'
import { gradientBackground } from '../components/AuthLayout.jsx'
import { useAuth } from '../auth/AuthContext.js'

function HomePage() {
  const { token, user, logout } = useAuth()
  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        p: 2,
        background: gradientBackground,
      }}
    >
      <Stack
        spacing={4}
        sx={{
          alignItems: 'center',
          textAlign: 'center',
          width: '100%',
          maxWidth: 640,
          px: { xs: 3, sm: 8 },
          py: { xs: 6, sm: 8 },
          borderRadius: 4,
          bgcolor: 'rgba(255, 255, 255, 0.1)',
          border: '1px solid rgba(255, 255, 255, 0.2)',
          boxShadow: '0 20px 50px rgba(0, 0, 0, 0.2)',
          backdropFilter: 'blur(8px)',
        }}
      >
        <Logo size="large" />

        <Stack spacing={1.5} sx={{ alignItems: 'center' }}>
          <Typography variant="h4" component="h1" sx={{ color: 'common.white' }}>
            Jogo da forca multiplayer
          </Typography>
          <Typography sx={{ color: 'rgba(255, 255, 255, 0.8)', maxWidth: 400, fontSize: 18 }}>
            Crie uma sala, chame seus amigos e descubra a palavra antes deles.
          </Typography>
        </Stack>

        {token ? (
          // Logado: cumprimenta e oferece jogar ou sair.
          <Stack spacing={2} sx={{ alignItems: 'center' }}>
            <Typography sx={{ color: 'common.white', fontSize: 18 }}>
              Olá, <strong>{user?.username ?? '...'}</strong>!
            </Typography>
            <Stack
              direction={{ xs: 'column', sm: 'row' }}
              spacing={2}
              sx={{ justifyContent: 'center' }}
            >
              <Button
                component={RouterLink}
                to="/rooms"
                variant="contained"
                size="large"
                sx={{
                  bgcolor: 'common.white',
                  color: 'primary.main',
                  px: 5,
                  '&:hover': { bgcolor: 'grey.100' },
                }}
              >
                Jogar
              </Button>
              <Button
                onClick={logout}
                variant="outlined"
                size="large"
                sx={{
                  color: 'common.white',
                  borderColor: 'common.white',
                  px: 5,
                  '&:hover': { borderColor: 'common.white', bgcolor: 'rgba(255, 255, 255, 0.1)' },
                }}
              >
                Sair
              </Button>
            </Stack>
            <Button component={RouterLink} to="/ranking" sx={{ color: 'common.white' }}>
              Ranking
            </Button>
            <Button component={RouterLink} to="/history" sx={{ color: 'common.white' }}>
              Histórico
            </Button>
          </Stack>
        ) : (
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={2}
            sx={{ justifyContent: 'center' }}
          >
            <Button
              component={RouterLink}
              to="/login"
              variant="contained"
              size="large"
              sx={{
                bgcolor: 'common.white',
                color: 'primary.main',
                px: 5,
                '&:hover': { bgcolor: 'grey.100' },
              }}
            >
              Entrar
            </Button>
            <Button
              component={RouterLink}
              to="/register"
              variant="outlined"
              size="large"
              sx={{
                color: 'common.white',
                borderColor: 'common.white',
                px: 5,
                '&:hover': { borderColor: 'common.white', bgcolor: 'rgba(255, 255, 255, 0.1)' },
              }}
            >
              Criar conta
            </Button>
          </Stack>
        )}
      </Stack>
    </Box>
  )
}

export default HomePage
