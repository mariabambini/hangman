/*
 * Cliente HTTP para adicionar o token JWT e converter erros em instâncias de ApiError
 * Data última atualização: 12/12/2026
 */

const GENERIC_MESSAGE = 'Não foi possível se comunicar com o servidor'

// Erro do backend
export class ApiError extends Error {
  constructor(status, message) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

// Requisição. Em caso de erro, lança ApiError com a mensagem do backend
export async function request(path, { token, ...options } = {}) {
  let response

  try {
    response = await fetch(path, {
      ...options,
      headers: {
        ...(options.body && { 'Content-Type': 'application/json' }),
        ...(token && { Authorization: `Bearer ${token}` }),
        ...options.headers,
      },
    })
  } catch {
    throw new ApiError(0, GENERIC_MESSAGE)
  }

  const data = await response.json().catch(() => null)

  if (!response.ok) {
    throw new ApiError(response.status, data?.message ?? GENERIC_MESSAGE)
  }

  return data
}

// Retorna a query como instância de String
export function queryString(params) {
  const query = new URLSearchParams()

  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null) {
      query.set(key, String(value))
    }
  }

  const text = query.toString()

  return text ? `?${text}` : ''
}
