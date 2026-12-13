/*
 * Requisições REST do ranking global
 * Data última atualização: 12/12/2026
 */

import { request, queryString } from './http.js'

export function getRanking(token, limit) {
  const query = `/api/rankings${queryString({ limit })}`

  return request(query, { token })
}
