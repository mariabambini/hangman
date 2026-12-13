/*
 * Interface para listar, criar e entrar em salas.
 * Data última atualização: 12/12/2026
 */

import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router'
import Alert from '@mui/material/Alert'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import Add from '@mui/icons-material/Add'
import GroupsOutlined from '@mui/icons-material/GroupsOutlined'
import MeetingRoomOutlined from '@mui/icons-material/MeetingRoomOutlined'
import Refresh from '@mui/icons-material/Refresh'
import { useAuth } from '../auth/AuthContext.js'
import * as roomsApi from '../api/rooms.js'
import AppHeader from '../components/AppHeader.jsx'

const STATUS_LABELS = {
  WAITING: 'Sala ativa',
  FULL: 'Cheia',
  PLAYING: 'Em andamento',
  FINISHED: 'Finalizada',
  CLOSED: 'Fechada',
}

const STATUS_COLORS = {
  WAITING: 'success',
  FULL: 'warning',
  PLAYING: 'info',
  FINISHED: 'default',
  CLOSED: 'default',
}

const MIN_PLAYERS = 2
const MAX_PLAYERS = 20

function formatDate(value) {
  if (!value) return 'Data indisponível'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return 'Data indisponível'
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(date)
}

async function fetchAvailableRooms(token) {
  const summaries = await roomsApi.listRooms(token)
  return Promise.all(summaries.map((room) => roomsApi.getRoom(token, room.id)))
}

function RoomsPage() {
  const { token, user } = useAuth()
  const navigate = useNavigate()
  const [rooms, setRooms] = useState([])
  const [loadingRooms, setLoadingRooms] = useState(true)
  const [loadingError, setLoadingError] = useState('')
  const [formError, setFormError] = useState('')
  const [actionError, setActionError] = useState('')
  const [notice, setNotice] = useState('')
  const [name, setName] = useState('')
  const [maxPlayers, setMaxPlayers] = useState('4')
  const [fieldErrors, setFieldErrors] = useState({})
  const [creating, setCreating] = useState(false)
  const [joiningRoomId, setJoiningRoomId] = useState(null)
  const [currentRoom, setCurrentRoom] = useState(null)

  const loadRooms = useCallback(
    async ({ silent = false } = {}) => {
      if (!silent) setLoadingRooms(true)
      setLoadingError('')
      try {
        const details = await fetchAvailableRooms(token)
        setRooms(details)
      } catch (error) {
        setLoadingError(error.message)
      } finally {
        if (!silent) setLoadingRooms(false)
      }
    },
    [token],
  )

  useEffect(() => {
    let active = true

    async function loadInitialRooms() {
      roomsApi
        .getCurrentRoom(token)
        .then((r) => {
          if (active) setCurrentRoom(r)
        })
        .catch(() => {})

      try {
        const details = await fetchAvailableRooms(token)
        if (active) setRooms(details)
      } catch (error) {
        if (active) setLoadingError(error.message)
      } finally {
        if (active) setLoadingRooms(false)
      }
    }

    loadInitialRooms()
    return () => {
      active = false
    }
  }, [token])

  async function handleCreate(event) {
    event.preventDefault()
    setFormError('')
    setActionError('')
    setNotice('')

    const errors = {}
    const trimmedName = name.trim()
    const capacity = Number(maxPlayers)
    if (trimmedName.length < 2 || trimmedName.length > 50) {
      errors.name = 'O nome deve ter de 2 a 50 caracteres.'
    }
    if (!Number.isInteger(capacity) || capacity < MIN_PLAYERS) {
      errors.maxPlayers = `A sala precisa permitir pelo menos ${MIN_PLAYERS} jogadores.`
    } else if (capacity > MAX_PLAYERS) {
      errors.maxPlayers = `Você pode definir até ${MAX_PLAYERS} participantes por sala.`
    }
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) return

    setCreating(true)
    try {
      const room = await roomsApi.createRoom(token, trimmedName, capacity)
      navigate(`/rooms/${room.id}/lobby`)
    } catch (error) {
      setFormError(error.message)
    } finally {
      setCreating(false)
    }
  }

  async function handleJoin(room) {
    setJoiningRoomId(room.id)
    setActionError('')
    try {
      const alreadyInside = room.participants?.some((participant) => participant.id === user?.id)
      if (alreadyInside) {
        navigate(`/rooms/${room.id}/lobby`)
        return
      }
      const joinedRoom = await roomsApi.joinRoom(token, room.id)
      setRooms((current) => current.map((item) => (item.id === joinedRoom.id ? joinedRoom : item)))
      navigate(`/rooms/${joinedRoom.id}/lobby`)
    } catch (error) {
      setActionError(error.message)
      await loadRooms({ silent: true })
    } finally {
      setJoiningRoomId(null)
    }
  }

  // Sai da sala em que o usuário está e atualiza a lista
  async function handleLeaveCurrent() {
    try {
      await roomsApi.leaveRoom(token, currentRoom.id)
    } catch {
      // Já fora da sala: segue normalmente.
    }
    setCurrentRoom(null)
    await loadRooms({ silent: true })
  }

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', pb: 6 }}>
      <AppHeader title="Salas de jogo" />

      <Container maxWidth="xl" sx={{ mt: { xs: 3, sm: 4 } }}>
        <Stack spacing={2.5}>
          {currentRoom && (
            <Alert
              severity="info"
              action={
                <>
                  <Button
                    color="inherit"
                    size="small"
                    onClick={() =>
                      navigate(
                        `/rooms/${currentRoom.id}/${currentRoom.status === 'PLAYING' ? 'game' : 'lobby'}`,
                      )
                    }
                  >
                    Voltar à sala
                  </Button>
                  <Button color="inherit" size="small" onClick={handleLeaveCurrent}>
                    Sair da sala
                  </Button>
                </>
              }
            >
              Você está na sala “{currentRoom.name}”. Para criar ou entrar em outra sala, saia desta
              primeiro.
            </Alert>
          )}
          {notice && (
            <Alert severity="success" onClose={() => setNotice('')}>
              {notice}
            </Alert>
          )}
          {actionError && (
            <Alert severity="error" onClose={() => setActionError('')}>
              {actionError}
            </Alert>
          )}

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', md: 'minmax(320px, 0.9fr) minmax(0, 1.6fr)' },
              gap: { xs: 2, md: 3 },
              alignItems: 'start',
            }}
          >
            <Paper component="section" sx={{ p: { xs: 2.5, sm: 3 } }}>
              <Stack spacing={2.5} component="form" onSubmit={handleCreate} noValidate>
                <Box>
                  <Typography variant="h6" component="h2">
                    Criar sala
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    Convide outras pessoas para jogar com você.
                  </Typography>
                </Box>
                {formError && <Alert severity="error">{formError}</Alert>}
                <TextField
                  label="Nome da sala"
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                  error={Boolean(fieldErrors.name)}
                  helperText={fieldErrors.name ?? 'De 2 a 50 caracteres'}
                  inputProps={{ maxLength: 50 }}
                  fullWidth
                />
                <TextField
                  label="Limite de jogadores"
                  type="number"
                  value={maxPlayers}
                  onChange={(event) => setMaxPlayers(event.target.value)}
                  error={Boolean(fieldErrors.maxPlayers)}
                  helperText={
                    fieldErrors.maxPlayers ??
                    `Escolha de ${MIN_PLAYERS} a ${MAX_PLAYERS} participantes`
                  }
                  inputProps={{ min: MIN_PLAYERS, max: MAX_PLAYERS, step: 1 }}
                  fullWidth
                />
                <Button
                  type="submit"
                  variant="contained"
                  size="large"
                  startIcon={<Add />}
                  loading={creating}
                >
                  Criar sala
                </Button>
              </Stack>
            </Paper>

            <Paper component="section" sx={{ p: { xs: 2.5, sm: 3 }, position: 'relative' }}>
              <Button
                aria-label="Atualizar salas"
                title="Atualizar salas"
                onClick={() => loadRooms()}
                disabled={loadingRooms}
                sx={{ position: 'absolute', top: 12, right: 12, minWidth: 44, px: 1 }}
              >
                {loadingRooms ? <CircularProgress size={20} /> : <Refresh />}
              </Button>

              <Stack spacing={2.5}>
                <Box sx={{ pr: 6 }}>
                  <Typography variant="h6" component="h2">
                    Salas disponíveis
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    Escolha uma sala para ver os participantes e entrar.
                  </Typography>
                </Box>

                {loadingError && (
                  <Alert
                    severity="error"
                    action={
                      <Button color="inherit" size="small" onClick={() => loadRooms()}>
                        Tentar novamente
                      </Button>
                    }
                  >
                    Não foi possível carregar as salas: {loadingError}
                  </Alert>
                )}

                {loadingRooms ? (
                  <Stack alignItems="center" spacing={1.5} sx={{ py: 5 }}>
                    <CircularProgress />
                    <Typography color="text.secondary">Carregando salas…</Typography>
                  </Stack>
                ) : !loadingError && rooms.length === 0 ? (
                  <Stack
                    alignItems="center"
                    justifyContent="center"
                    spacing={2}
                    sx={{ py: { xs: 6, md: 8 }, minHeight: 420, textAlign: 'center' }}
                  >
                    <Box sx={{ display: 'flex', justifyContent: 'center', width: '100%' }}>
                      <MeetingRoomOutlined color="action" sx={{ fontSize: 160 }} />
                    </Box>
                    <Typography variant="subtitle1">Nenhuma sala disponível agora</Typography>
                    <Typography variant="body2" color="text.secondary">
                      Crie uma sala ou atualize a lista daqui a pouco.
                    </Typography>
                  </Stack>
                ) : (
                  <Stack spacing={1.5}>
                    {rooms.map((room) => (
                      <RoomCard
                        key={room.id}
                        room={room}
                        userId={user?.id}
                        joining={joiningRoomId === room.id}
                        onJoin={() => handleJoin(room)}
                      />
                    ))}
                  </Stack>
                )}
              </Stack>
            </Paper>
          </Box>
        </Stack>
      </Container>
    </Box>
  )
}

function RoomCard({ room, userId, joining, onJoin }) {
  const creator = room.participants?.find((participant) => participant.id === room.ownerId)
  const alreadyInside = room.participants?.some((participant) => participant.id === userId)

  return (
    <Paper variant="outlined" sx={{ p: 2, borderColor: 'divider' }}>
      <Stack spacing={1.5}>
        <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" gap={1}>
          <Box>
            <Typography variant="subtitle1" fontWeight={800}>
              {room.name}
            </Typography>
            <Typography variant="caption" color="text.secondary">
              Criada por {creator?.username ?? 'jogador'} · {formatDate(room.createdAt)}
            </Typography>
          </Box>
          <Chip
            label={STATUS_LABELS[room.status] ?? room.status}
            color={STATUS_COLORS[room.status] ?? 'default'}
            size="small"
            sx={{ alignSelf: 'flex-start', mt: { sm: 3.5 }, ml: { sm: 1.5 } }}
          />
        </Stack>

        <Stack direction="row" spacing={1} alignItems="center">
          <GroupsOutlined fontSize="small" color="action" />
          <Typography variant="body2" color="text.secondary">
            {room.participantCount}/{room.maxPlayers} jogadores
          </Typography>
        </Stack>
        <ParticipantList participants={room.participants} currentUserId={userId} />

        <Button
          variant={alreadyInside ? 'outlined' : 'contained'}
          onClick={onJoin}
          loading={joining}
          startIcon={<MeetingRoomOutlined />}
          sx={{ alignSelf: 'flex-start' }}
        >
          Entrar na sala
        </Button>
      </Stack>
    </Paper>
  )
}

function ParticipantList({ participants = [], currentUserId }) {
  if (participants.length === 0) {
    return (
      <Typography variant="body2" color="text.secondary">
        Nenhum participante encontrado.
      </Typography>
    )
  }

  return (
    <Stack direction="row" spacing={1} useFlexGap flexWrap="wrap">
      {participants.map((participant) => (
        <Chip
          key={participant.id}
          avatar={<Avatar>{participant.username?.charAt(0)?.toUpperCase() ?? '?'}</Avatar>}
          label={
            participant.id === currentUserId
              ? `${participant.username} (você)`
              : participant.username
          }
          size="small"
          variant="outlined"
        />
      ))}
    </Stack>
  )
}

export default RoomsPage
