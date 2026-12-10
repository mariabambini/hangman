/*
 * Tela de cadastro de usuário.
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

function RegisterPage() {
  return (
    <AuthLayout
      title="Criar conta"
      subtitle="Escolha um nome de usuário para começar."
    >
      <Stack component="form" spacing={2}>
        <TextField
          label="Usuário"
          autoComplete="username"
          helperText="De 3 a 50 caracteres"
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
          autoComplete="new-password"
          helperText="Mínimo de 6 caracteres"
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
        <TextField
          label="Confirmar senha"
          type="password"
          autoComplete="new-password"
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
          Cadastrar
        </Button>

        <Typography variant="body2" sx={{ textAlign: 'center', color: 'text.secondary' }}>
          Já tem conta?{' '}
          <Link component={RouterLink} to="/login" sx={{ fontWeight: 700 }}>
            Entrar
          </Link>
        </Typography>
      </Stack>
    </AuthLayout>
  )
}

export default RegisterPage
