/*
 * Sala de espera com participantes sincronizados pelo WebSocket.
 * Data última atualização: 12/12/2026
 */

import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import Alert from '@mui/material/Alert'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Container from '@mui/material/Container'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogContentText from '@mui/material/DialogContentText'
import DialogTitle from '@mui/material/DialogTitle'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import ArrowBack from '@mui/icons-material/ArrowBack'
import ExitToApp from '@mui/icons-material/ExitToApp'
import PlayArrow from '@mui/icons-material/PlayArrow'
import { useAuth } from '../auth/AuthContext.js'
import * as roomsApi from '../api/rooms.js'
import Logo from '../components/Logo.jsx'
import { gradientBackground } from '../components/AuthLayout.jsx'

function applyRoomState(current, payload) {
  return {
    ...current,
    name: payload.roomName,
    status: payload.status,
    ownerId: payload.creatorId,
    maxPlayers: payload.maxPlayers,
    seq: payload.seq ?? current.seq,
    participants: payload.players ?? current.participants,
  }
}

function LobbyPage() {
  const { roomId } = useParams()
  const { token, user, logout } = useAuth()
  const navigate = useNavigate()
  const [room, setRoom] = useState(null)
  const [roomError, setRoomError] = useState(null)
  const [socketError, setSocketError] = useState('')
  const [actionError, setActionError] = useState('')
  const [starting, setStarting] = useState(false)
  const [leaving, setLeaving] = useState(false)
  const [confirmDeleteOpen, setConfirmDeleteOpen] = useState(false)

  useEffect(() => {
    let active = true
    let socket
    let reconnectTimer

    if (!token || !user?.id) {
      return () => {
        active = false
      }
    }

    async function loadRoomAndConnect() {
      try {
        const details = await roomsApi.getRoom(token, roomId)
        if (!active) return
        setRoomError(null)
        setRoom({
          ...details,
          seq: 0,
          participants: details.participants.map((participant) => ({
            ...participant,
            connected: true,
          })),
        })
        if (!details.participants.some((participant) => participant.id === user?.id)) {
          setRoomError({
            roomId,
            message: 'Você não participa desta sala. Volte à lista para entrar.',
          })
          return
        }

        connect()
      } catch (error) {
        if (active) {
          setRoomError({ roomId, message: error.message })
        }
      }
    }

    function connect() {
      if (!active) return
      const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
      socket = new WebSocket(
        `${protocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
      )

      socket.onopen = () => {
        if (!active) return
        setSocketError('')
        socket.send(JSON.stringify({ type: 'JOIN_ROOM', roomId }))
      }

      socket.onmessage = (event) => {
        if (!active) return
        let message
        try {
          message = JSON.parse(event.data)
        } catch {
          setSocketError('O servidor enviou uma atualização inválida.')
          return
        }
        if (message.type === 'ERROR') {
          setSocketError(
            message.payload?.message ?? 'Não foi possível acompanhar a sala em tempo real.',
          )
          return
        }
        if (message.roomId !== roomId) return
        if (message.type === 'PLAYER_LEFT' && message.payload?.playerId === user?.id) {
          navigate('/rooms', { replace: true })
          return
        }

        setRoom((current) => {
          if (!current) return current
          const payload = message.payload ?? {}
          const eventSeq = payload.seq
          if (eventSeq != null) {
            if (eventSeq < current.seq) return current
            if (message.type !== 'ROOM_STATE' && eventSeq === current.seq) return current
          }
          if (message.type === 'ROOM_STATE' || message.type === 'GAME_STARTED') {
            return applyRoomState(current, payload)
          }
          if (message.type === 'PLAYER_JOINED' && payload.player) {
            const participants = current.participants.filter(
              (player) => player.id !== payload.player.id,
            )
            participants.push(payload.player)
            return {
              ...current,
              seq: eventSeq ?? current.seq,
              status:
                current.status !== 'PLAYING' && participants.length >= current.maxPlayers
                  ? 'FULL'
                  : current.status,
              participants,
            }
          }
          if (message.type === 'PLAYER_LEFT') {
            const participants = current.participants.filter(
              (player) => player.id !== payload.playerId,
            )
            return {
              ...current,
              seq: eventSeq ?? current.seq,
              ownerId: payload.creatorId ?? current.ownerId,
              status: current.status === 'FULL' ? 'WAITING' : current.status,
              participants,
            }
          }
          if (message.type === 'GAME_FINISHED') {
            return { ...current, seq: eventSeq ?? current.seq, status: 'FINISHED' }
          }
          return current
        })
      }

      socket.onerror = () => {
        if (active) setSocketError('Conexão em tempo real instável. Tentando reconectar…')
      }

      socket.onclose = () => {
        if (!active) return
        reconnectTimer = window.setTimeout(connect, 2500)
      }
    }

    loadRoomAndConnect()
    return () => {
      active = false
      window.clearTimeout(reconnectTimer)
      socket?.close()
    }
  }, [navigate, roomId, token, user?.id])

  async function handleLeave() {
    setLeaving(true)
    setActionError('')
    try {
      await roomsApi.leaveRoom(token, roomId)
      navigate('/rooms', { replace: true })
    } catch (error) {
      setActionError(error.message)
      setLeaving(false)
    }
  }

  function requestLeave() {
    if (isCreator && participants.length === 1) {
      setConfirmDeleteOpen(true)
      return
    }
    handleLeave()
  }

  async function handleStart() {
    setStarting(true)
    setActionError('')
    try {
      await roomsApi.startMatch(token, roomId)
      navigate(`/rooms/${roomId}/game`, { replace: true })
    } catch (error) {
      setActionError(error.message)
    } finally {
      setStarting(false)
    }
  }

  function handleLogout() {
    logout()
    navigate('/', { replace: true })
  }

  const activeRoom = room?.id === roomId ? room : null
  const roomStatus = activeRoom?.status
  useEffect(() => {
    if (roomStatus === 'PLAYING') navigate(`/rooms/${roomId}/game`, { replace: true })
  }, [roomStatus, roomId, navigate])
  const loadingError = roomError?.roomId === roomId ? roomError.message : ''
  const loading = !activeRoom && !loadingError
  const participants = activeRoom?.participants ?? []
  const isCreator = activeRoom?.ownerId === user?.id
  const waitingMessage =
    activeRoom?.status === 'PLAYING' ? 'Partida em andamento.' : 'Aguardando jogadores.'
  const isWaiting = activeRoom?.status !== 'PLAYING'
  const canStart =
    isCreator &&
    participants.length >= 2 &&
    ['WAITING', 'FULL', 'FINISHED'].includes(activeRoom?.status)

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', pb: 6 }}>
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

          <Typography
            variant="h5"
            component="h1"
            sx={{
              color: 'common.white',
              textAlign: 'center',
              order: { xs: 3, md: 0 },
              width: { xs: '100%', md: 'auto' },
              position: { md: 'absolute' },
              left: { md: '50%' },
              top: { md: '50%' },
              transform: { md: 'translate(-50%, -50%)' },
            }}
          >
            Sala de espera
          </Typography>

          <Stack direction="row" spacing={2.5} alignItems="center">
            <Typography
              variant="button"
              sx={{
                fontSize: 'medium',
                display: 'flex',
                alignItems: 'center',
                minHeight: 40,
                color: 'rgba(255,255,255,0.9)',
                whiteSpace: 'nowrap',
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
                alignSelf: 'center',
                '&:hover': { bgcolor: 'common.white' },
              }}
            >
              Sair
            </Button>
          </Stack>
        </Box>
      </Box>

      <Container maxWidth="lg" sx={{ mt: { xs: 3, sm: 4 } }}>
        <Stack spacing={2.5}>
          <Button
            startIcon={<ArrowBack />}
            onClick={() => navigate('/rooms')}
            sx={{ alignSelf: 'flex-start' }}
          >
            Voltar às salas
          </Button>

          {loadingError && (
            <Alert
              severity="error"
              action={
                <Button color="inherit" onClick={() => navigate('/rooms')}>
                  Ver salas
                </Button>
              }
            >
              {loadingError}
            </Alert>
          )}
          {actionError && (
            <Alert severity="error" onClose={() => setActionError('')}>
              {actionError}
            </Alert>
          )}
          {socketError && <Alert severity="warning">{socketError}</Alert>}

          {loading ? (
            <Paper sx={{ p: 5 }}>
              <Stack alignItems="center" spacing={2}>
                <CircularProgress />
                <Typography color="text.secondary">Carregando sala…</Typography>
              </Stack>
            </Paper>
          ) : activeRoom && !loadingError ? (
            <Stack spacing={3}>
              <Paper
                sx={{ p: { xs: 2.5, sm: 4 }, borderLeft: '5px solid', borderColor: 'primary.main' }}
              >
                <Stack spacing={3}>
                  <Stack
                    direction={{ xs: 'column', sm: 'row' }}
                    justifyContent="flex-start"
                    alignItems="flex-start"
                    gap={2}
                  >
                    <Box>
                      <Stack direction="row" alignItems="center" spacing={1.5} flexWrap="wrap">
                        <Typography variant="h4" component="h2">
                          {activeRoom.name}
                        </Typography>
                        <Chip
                          label="Sala ativa"
                          color="success"
                          size="small"
                          sx={{ transform: 'translateY(9px)' }}
                        />
                      </Stack>
                      <Typography color="text.secondary">
                        Sala de {activeRoom.maxPlayers} participantes · {participants.length}{' '}
                        presente{participants.length === 1 ? '' : 's'}
                      </Typography>
                    </Box>
                  </Stack>

                  <Box aria-live="polite">
                    <Typography variant="h6" component="h3" gutterBottom>
                      Participantes ({participants.length}/{activeRoom.maxPlayers})
                    </Typography>
                    {participants.length > 0 ? (
                      <Stack direction="row" spacing={1.25} useFlexGap flexWrap="wrap">
                        {participants.map((participant) => (
                          <Chip
                            key={participant.id}
                            avatar={
                              <Avatar>
                                {participant.username?.charAt(0)?.toUpperCase() ?? '?'}
                              </Avatar>
                            }
                            label={`${participant.username}${participant.id === activeRoom.ownerId ? ' · criador' : ''}${participant.id === user?.id ? ' (você)' : ''}`}
                            variant="outlined"
                            sx={{
                              py: 2.5,
                              bgcolor: '#fffaf7',
                              borderColor: 'rgba(168,50,28,0.2)',
                              '& .MuiChip-label': { px: 1.5 },
                            }}
                          />
                        ))}
                      </Stack>
                    ) : (
                      <Typography color="text.secondary">Nenhum participante na sala.</Typography>
                    )}
                  </Box>

                  <Alert
                    severity={isWaiting ? 'success' : 'info'}
                    icon={
                      isWaiting ? (
                        <CircularProgress size={18} thickness={5} color="success" />
                      ) : undefined
                    }
                  >
                    {waitingMessage}
                  </Alert>

                  <Stack
                    direction={{ xs: 'column-reverse', sm: 'row' }}
                    justifyContent="space-between"
                    spacing={3}
                  >
                    <Button
                      variant="outlined"
                      color="error"
                      startIcon={<ExitToApp />}
                      onClick={requestLeave}
                      loading={leaving}
                    >
                      Sair da sala
                    </Button>
                    {isCreator && (
                      <Button
                        variant="contained"
                        size="large"
                        startIcon={<PlayArrow />}
                        onClick={handleStart}
                        loading={starting}
                        disabled={!canStart || leaving}
                      >
                        {activeRoom.status === 'FINISHED'
                          ? 'Iniciar nova partida'
                          : 'Iniciar partida'}
                      </Button>
                    )}
                  </Stack>
                  {isCreator && participants.length < 2 && activeRoom.status !== 'PLAYING' && (
                    <Typography variant="body2" color="text.secondary" textAlign="right">
                      É necessário ter pelo menos 2 participantes para iniciar.
                    </Typography>
                  )}
                  {!isCreator && activeRoom.status !== 'PLAYING' && (
                    <Typography
                      variant="body2"
                      color="text.secondary"
                      textAlign={{ xs: 'left', sm: 'right' }}
                    >
                      Apenas o criador da sala pode iniciar a partida.
                    </Typography>
                  )}
                </Stack>
              </Paper>
            </Stack>
          ) : null}
        </Stack>
      </Container>

      <Dialog
        open={confirmDeleteOpen}
        onClose={() => !leaving && setConfirmDeleteOpen(false)}
        aria-labelledby="delete-room-dialog-title"
        aria-describedby="delete-room-dialog-description"
      >
        <DialogTitle id="delete-room-dialog-title">Excluir sala ao sair?</DialogTitle>
        <DialogContent>
          <DialogContentText id="delete-room-dialog-description">
            Você é o criador e o único participante. Ao sair, a sala será excluída. Deseja
            continuar?
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmDeleteOpen(false)} disabled={leaving}>
            Cancelar
          </Button>
          <Button onClick={handleLeave} color="error" variant="contained" loading={leaving}>
            Sair e excluir sala
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  )
}

export default LobbyPage
