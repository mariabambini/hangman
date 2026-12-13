/*
 * Hook para encontrar a sala em que o usuário está e entregar o id como prop para as páginas.
 * Data última atualização: 12/12/2026
 */

import { useEffect, useState } from 'react'
import { Navigate } from 'react-router'
import Alert from '@mui/material/Alert'
import CircularProgress from '@mui/material/CircularProgress'
import Container from '@mui/material/Container'
import Stack from '@mui/material/Stack'
import { getCurrentRoom } from '../api/rooms.js'
import { useAuth } from '../auth/AuthContext.js'

function CurrentRoomHook({ children }) {
  const { token } = useAuth()
  const [state, setState] = useState({ roomId: null, loading: true, error: '' })

  useEffect(() => {
    let active = true

    getCurrentRoom(token)
      .then((room) => {
        if (active) setState({ roomId: room?.id ?? null, loading: false, error: '' })
      })
      .catch((e) => {
        if (active) setState({ roomId: null, loading: false, error: e.message })
      })
    return () => {
      active = false
    }
  }, [token])

  if (state.loading) {
    return (
      <Stack sx={{ alignItems: 'center', mt: 10 }}>
        <CircularProgress />
      </Stack>
    )
  }
  if (state.error) {
    return (
      <Container maxWidth="sm" sx={{ mt: 8 }}>
        <Alert severity="error">{state.error}</Alert>
      </Container>
    )
  }
  if (!state.roomId) return <Navigate to="/rooms" replace />

  return children(state.roomId)
}

export default CurrentRoomHook
