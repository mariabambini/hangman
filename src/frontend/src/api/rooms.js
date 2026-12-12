/*
 * Funções que chamam as rotas de salas do backend.
 * Data última atualização: 12/12/2026
 */

async function request(path, token, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`,
      ...options.headers,
    },
  })

  const data = await response.json().catch(() => null)
  if (!response.ok) {
    throw new Error(data?.message ?? 'Não foi possível falar com o servidor.')
  }
  return data
}

/** Busca as salas disponíveis para entrada. */
export function listRooms(token) {
  return request('/api/rooms', token)
}

/** Busca os detalhes e participantes de uma sala. */
export function getRoom(token, roomId) {
  return request(`/api/rooms/${roomId}`, token)
}

/** Cria uma sala e adiciona o usuário autenticado como criador. */
export function createRoom(token, name, maxPlayers) {
  return request('/api/rooms', token, {
    method: 'POST',
    body: JSON.stringify({ name, maxPlayers }),
  })
}

/** Adiciona o usuário autenticado à sala. */
export function joinRoom(token, roomId) {
  return request(`/api/rooms/${roomId}/join`, token, { method: 'POST' })
}

/** Remove o usuário autenticado da sala. */
export function leaveRoom(token, roomId) {
  return request(`/api/rooms/${roomId}/leave`, token, { method: 'POST' })
}

/** Inicia uma partida na sala, se o usuário for o criador e houver participantes suficientes. */
export function startMatch(token, roomId) {
  return request(`/api/rooms/${roomId}/start`, token, { method: 'POST' })
}
