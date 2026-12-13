/*
 * Funções que chamam as rotas de salas do backend.
 * Data última atualização: 12/12/2026
 */

import { request } from './http.js'

export const listRooms = (token) => request('/api/rooms', { token })
export const getRoom = (token, roomId) => request(`/api/rooms/${roomId}`, { token })
export const getCurrentRoom = (token) => request('/api/rooms/current', { token })
export const joinRoom = (token, roomId) =>
  request(`/api/rooms/${roomId}/join`, { token, method: 'POST' })
export const leaveRoom = (token, roomId) =>
  request(`/api/rooms/${roomId}/leave`, { token, method: 'POST' })
export const startMatch = (token, roomId) =>
  request(`/api/rooms/${roomId}/start`, { token, method: 'POST' })

// Cria uma nova sala
export function createRoom(token, name, maxPlayers) {
  return request('/api/rooms', {
    token,
    method: 'POST',
    body: JSON.stringify({ name, maxPlayers }),
  })
}
