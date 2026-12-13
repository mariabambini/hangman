/*
 * Requisições REST do histórico de partidas do usuário autenticado
 * Data última atualização: 12/12/2026
 */

import { request, queryString } from './http.js'

export function getMatchHistory(token, { page, size } = {}) {
  const query = `/api/users/me/matches${queryString({ page, size })}`

  return request(query, { token })
}
