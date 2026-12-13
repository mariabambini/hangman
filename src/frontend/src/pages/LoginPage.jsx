/*
 * Tela de login.
 * Data última atualização: 10/12/2026
 */
import { Link as RouterLink, useNavigate } from 'react-router'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import TextField from '@mui/material/TextField'
import InputAdornment from '@mui/material/InputAdornment'
import Button from '@mui/material/Button'
import Link from '@mui/material/Link'
import PersonOutlined from '@mui/icons-material/PersonOutlined'
import LockOutlined from '@mui/icons-material/LockOutlined'
import AuthLayout from '../components/AuthLayout.jsx'
import { useState } from 'react'
import { useAuth } from '../auth/AuthContext.js'
import Alert from '@mui/material/Alert'

// Valida os campos antes de chamar a API.
function validate(username, password) {
  const errors = {}
  if (!username.trim()) {
    errors.username = 'Informe o usuário'
  }
  if (!password.trim()) {
    errors.password = 'Informe uma senha'
  }
  return errors
}

function LoginPage() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const { login } = useAuth()
  const navigate = useNavigate()

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')

    const errors = validate(username, password)
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) {
      return // tem erro de campo: nem chama a API
    }

    setLoading(true)
    try {
      await login(username.trim(), password)
      navigate('/rooms')
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout title="Entrar" subtitle="Entre para jogar com seus amigos.">
      <Stack component="form" onSubmit={handleSubmit} noValidate spacing={2}>
        {error && <Alert severity="error">{error}</Alert>}
        <TextField
          label="Usuário"
          autoComplete="username"
          fullWidth
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          error={Boolean(fieldErrors.username)}
          helperText={fieldErrors.username}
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
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={Boolean(fieldErrors.password)}
          helperText={fieldErrors.password}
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

        <Button type="submit" variant="contained" size="large" fullWidth loading={loading}>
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
