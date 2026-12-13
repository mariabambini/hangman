/*
 * Cabeçalho das páginas internas
 * Data última atualização: 12/12/2026
 */

import { Link as RouterLink, useNavigate } from 'react-router'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useAuth } from '../auth/AuthContext.js'
import { gradientBackground } from './AuthLayout.jsx'
import Logo from './Logo.jsx'

const NAV = [
  { to: '/rooms', label: 'Salas' },
  { to: '/ranking', label: 'Ranking' },
  { to: '/history', label: 'Histórico' },
]

function AppHeader({ title }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/')
  }

  return (
    <Box sx={{ background: gradientBackground, color: 'common.white', py: { xs: 1.5, sm: 2 } }}>
      <Box
        sx={{
          position: 'relative',
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          rowGap: 1,
          px: { xs: 1.5, md: 2 },
          minHeight: 64,
        }}
      >
        <Box sx={{ zoom: 0.8 }}>
          <Logo />
        </Box>

        {/* O título só fica centralizado em telas largas, para não cobrir a navegação. */}
        <Typography
          variant="h5"
          component="h1"
          sx={{
            color: 'common.white',
            textAlign: 'center',
            order: { xs: 3, lg: 0 },
            width: { xs: '100%', lg: 'auto' },
            position: { lg: 'absolute' },
            left: { lg: '50%' },
            top: { lg: '50%' },
            transform: { lg: 'translate(-50%, -50%)' },
          }}
        >
          {title}
        </Typography>

        <Stack
          direction="row"
          spacing={1}
          useFlexGap
          sx={{ alignItems: 'center', flexWrap: 'wrap' }}
        >
          {NAV.map((item) => (
            <Button
              key={item.to}
              component={RouterLink}
              to={item.to}
              sx={{ color: 'common.white' }}
            >
              {item.label}
            </Button>
          ))}
          <Typography
            variant="button"
            sx={{
              fontSize: 'medium',
              color: 'rgba(255,255,255,0.9)',
              whiteSpace: 'nowrap',
              px: 1,
            }}
          >
            Olá, {user?.username ?? 'jogador'}!
          </Typography>
          <Button
            variant="contained"
            onClick={handleLogout}
            sx={{
              color: 'primary.dark',
              bgcolor: 'rgba(255,255,255,0.92)',
              borderRadius: 1,
              px: 2.5,
              minHeight: 40,
              '&:hover': { bgcolor: 'common.white' },
            }}
          >
            Sair
          </Button>
        </Stack>
      </Box>
    </Box>
  )
}

export default AppHeader
