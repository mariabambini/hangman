/*
 * Tela de cadastro de usuário.
 * Criado em: 10/12/2026
 */
import { useState } from 'react'
import { Link as RouterLink, useNavigate } from 'react-router'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import TextField from '@mui/material/TextField'
import InputAdornment from '@mui/material/InputAdornment'
import Button from '@mui/material/Button'
import Link from '@mui/material/Link'
import Alert from '@mui/material/Alert'
import PersonOutlined from '@mui/icons-material/PersonOutlined'
import LockOutlined from '@mui/icons-material/LockOutlined'
import AuthLayout from '../components/AuthLayout.jsx'
import { useAuth } from '../auth/AuthContext.js'

// Mesmas regras do RegisterRequest no backend.
const USERNAME_MIN = 3
const USERNAME_MAX = 50
const PASSWORD_MIN = 6
const PASSWORD_MAX = 72

// Confere os campos antes de chamar a API. 
function validate(username, password, confirmPassword) {
  const errors = {}
  const name = username.trim()

  if (!name) {
    errors.username = 'Informe o usuário'
  } else if (name.length < USERNAME_MIN || name.length > USERNAME_MAX) {
    errors.username = `O usuário deve ter de ${USERNAME_MIN} a ${USERNAME_MAX} caracteres`
  }

  if (!password.trim()) {
    errors.password = 'Informe uma senha'
  } else if (password.length < PASSWORD_MIN) {
    errors.password = `A senha deve ter no mínimo ${PASSWORD_MIN} caracteres`
  } else if (password.length > PASSWORD_MAX) {
    errors.password = `A senha deve ter no máximo ${PASSWORD_MAX} caracteres`
  }

  if (confirmPassword !== password) {
    errors.confirmPassword = 'As senhas não coincidem'
  }

  return errors
}

function RegisterPage() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const { register } = useAuth()
  const navigate = useNavigate()

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')

    const errors = validate(username, password, confirmPassword)
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) {
      return // tem erro de campo: nem chama a API
    }

    setLoading(true)
    try {
      await register(username.trim(), password)
      navigate('/rooms')
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout
      title="Criar conta"
      subtitle="Escolha um nome de usuário para começar."
    >
      <Stack component="form" onSubmit={handleSubmit} noValidate spacing={2}>
        {error && <Alert severity="error">{error}</Alert>}

        <TextField
          label="Usuário"
          autoComplete="username"
          fullWidth
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          error={Boolean(fieldErrors.username)}
          helperText={fieldErrors.username ?? `De ${USERNAME_MIN} a ${USERNAME_MAX} caracteres`}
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
          fullWidth
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={Boolean(fieldErrors.password)}
          helperText={fieldErrors.password ?? `Mínimo de ${PASSWORD_MIN} caracteres`}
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
          value={confirmPassword}
          onChange={(e) => setConfirmPassword(e.target.value)}
          error={Boolean(fieldErrors.confirmPassword)}
          helperText={fieldErrors.confirmPassword}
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

        <Button
          type="submit"
          variant="contained"
          size="large"
          fullWidth
          loading={loading}
        >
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
