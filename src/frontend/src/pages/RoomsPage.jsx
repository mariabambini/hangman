/*
 * Interface para listar, criar e entrar em salas.
 * Data última atualização: 11/12/2026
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
import Logo from '../components/Logo.jsx'
import { gradientBackground } from '../components/AuthLayout.jsx'

const STATUS_LABELS = {
  WAITING: 'Aguardando',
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
  const { token, user, logout } = useAuth()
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
  const [openedRoom, setOpenedRoom] = useState(null)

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

  function handleLogout() {
    logout()
    navigate('/')
  }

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
    if (!Number.isInteger(capacity) || capacity < 2) {
      errors.maxPlayers = 'A sala precisa permitir pelo menos 2 jogadores.'
    }
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) return

    setCreating(true)
    try {
      const room = await roomsApi.createRoom(token, trimmedName, capacity)
      setOpenedRoom(room)
      setName('')
      setNotice(`Sala “${room.name}” criada. Você já está nela.`)
      await loadRooms({ silent: true })
    } catch (error) {
      setFormError(error.message)
    } finally {
      setCreating(false)
    }
  }

  async function handleJoin(room) {
    setJoiningRoomId(room.id)
    setActionError('')
    setNotice('')
    try {
      const joinedRoom = await roomsApi.joinRoom(token, room.id)
      setOpenedRoom(joinedRoom)
      setRooms((current) => current.map((item) => (item.id === joinedRoom.id ? joinedRoom : item)))
      setNotice(`Você entrou na sala “${joinedRoom.name}”.`)
      await loadRooms({ silent: true })
    } catch (error) {
      setActionError(error.message)
      await loadRooms({ silent: true })
    } finally {
      setJoiningRoomId(null)
    }
  }

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', pb: 6 }}>
      <Box sx={{ background: gradientBackground, color: 'common.white', py: { xs: 3, sm: 4 } }}>
        <Container maxWidth="lg">
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={2}
            alignItems={{ xs: 'stretch', sm: 'center' }}
            justifyContent="space-between"
          >
            <Stack direction="row" spacing={2} alignItems="center">
              <Logo />
              <Box>
                <Typography variant="h5" component="h1" sx={{ color: 'common.white' }}>
                  Salas de jogo
                </Typography>
                <Typography sx={{ color: 'rgba(255,255,255,0.8)' }}>
                  Olá, {user?.username ?? 'jogador'}!
                </Typography>
              </Box>
            </Stack>
            <Button
              variant="outlined"
              onClick={handleLogout}
              sx={{
                color: 'common.white',
                borderColor: 'rgba(255,255,255,0.7)',
                alignSelf: { xs: 'flex-start', sm: 'auto' },
                '&:hover': { borderColor: 'common.white', bgcolor: 'rgba(255,255,255,0.1)' },
              }}
            >
              Sair
            </Button>
          </Stack>
        </Container>
      </Box>

      <Container maxWidth="lg" sx={{ mt: { xs: 3, sm: 4 } }}>
        <Stack spacing={2.5}>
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

          {openedRoom && (
            <Paper
              sx={{ p: { xs: 2.5, sm: 3 }, borderLeft: '5px solid', borderColor: 'primary.main' }}
            >
              <Stack spacing={1.5}>
                <Stack
                  direction={{ xs: 'column', sm: 'row' }}
                  justifyContent="space-between"
                  gap={1}
                >
                  <Box>
                    <Typography variant="h6">{openedRoom.name}</Typography>
                    <Typography variant="body2" color="text.secondary">
                      Sala aberta · criada em {formatDate(openedRoom.createdAt)}
                    </Typography>
                  </Box>
                  <Chip
                    label={STATUS_LABELS[openedRoom.status] ?? openedRoom.status}
                    color={STATUS_COLORS[openedRoom.status] ?? 'default'}
                    size="small"
                  />
                </Stack>
                <Typography variant="subtitle2">
                  Participantes ({openedRoom.participantCount}/{openedRoom.maxPlayers})
                </Typography>
                <ParticipantList participants={openedRoom.participants} currentUserId={user?.id} />
              </Stack>
            </Paper>
          )}

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', md: 'minmax(260px, 0.8fr) minmax(0, 1.5fr)' },
              gap: 3,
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
                  helperText={fieldErrors.maxPlayers ?? 'Mínimo de 2 jogadores'}
                  inputProps={{ min: 2, step: 1 }}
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

            <Paper component="section" sx={{ p: { xs: 2.5, sm: 3 } }}>
              <Stack spacing={2.5}>
                <Stack direction="row" justifyContent="space-between" alignItems="center" gap={1}>
                  <Box>
                    <Typography variant="h6" component="h2">
                      Salas disponíveis
                    </Typography>
                    <Typography variant="body2" color="text.secondary">
                      Escolha uma sala para ver os participantes e entrar.
                    </Typography>
                  </Box>
                  <Button
                    aria-label="Atualizar salas"
                    title="Atualizar salas"
                    onClick={() => loadRooms()}
                    disabled={loadingRooms}
                    sx={{ minWidth: 44, px: 1 }}
                  >
                    {loadingRooms ? <CircularProgress size={20} /> : <Refresh />}
                  </Button>
                </Stack>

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
                  <Stack alignItems="center" spacing={1.5} sx={{ py: 5, textAlign: 'center' }}>
                    <MeetingRoomOutlined color="action" sx={{ fontSize: 42 }} />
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
            sx={{ alignSelf: { xs: 'flex-start', sm: 'center' } }}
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
          {alreadyInside ? 'Abrir sala' : 'Entrar na sala'}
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
