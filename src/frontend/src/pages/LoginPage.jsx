/*
 * Tela de login.
 * Criado em: 10/12/2026
 */
import { Link as RouterLink } from 'react-router'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import TextField from '@mui/material/TextField'
import InputAdornment from '@mui/material/InputAdornment'
import Button from '@mui/material/Button'
import Link from '@mui/material/Link'
import PersonOutlined from '@mui/icons-material/PersonOutlined'
import LockOutlined from '@mui/icons-material/LockOutlined'
import AuthLayout from '../components/AuthLayout.jsx'

function LoginPage() {
  return (
    <AuthLayout title="Entrar" subtitle="Entre para jogar com seus amigos.">
      <Stack component="form" spacing={2}>
        <TextField
          label="Usuário"
          autoComplete="username"
          fullWidth
          slotProps={{
            input: {
              startAdornment: (
                <InputAdornment position="start">
                  <PersonOutlined />
                </InputAdornment>
              ),
            },
          }}
        />
        <TextField
          label="Senha"
          type="password"
          autoComplete="current-password"
          fullWidth
          slotProps={{
            input: {
              startAdornment: (
                <InputAdornment position="start">
                  <LockOutlined />
                </InputAdornment>
              ),
            },
          }}
        />

        <Button type="submit" variant="contained" size="large" fullWidth>
          Entrar
        </Button>

        <Typography variant="body2" sx={{ textAlign: 'center', color: 'text.secondary' }}>
          Não tem conta?{' '}
          <Link component={RouterLink} to="/register" sx={{ fontWeight: 700 }}>
            Cadastre-se
          </Link>
        </Typography>
      </Stack>
    </AuthLayout>
  )
}

export default LoginPage
