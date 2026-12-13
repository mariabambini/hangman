/*
 * Conecta ao websocket, entra na sala e mantém o estado do jogo atualizado
 * Data última atualização: 12/12/2026
 */

import { useCallback, useEffect, useReducer, useRef, useState } from 'react'
import { gameReducer, initialState } from './gameReducer.js'

const MAX_FAILED_ATTEMPTS = 5

// Eventos que contém 'seq' e precisam chegar em ordem.
const SEQUENCED = new Set(['PLAYER_JOINED', 'PLAYER_LEFT', 'LETTER_GUESSED', 'GAME_FINISHED'])

// status possíveis são 'connecting', 'open', 'closed', 'failed'
export function useGameSocket(roomId, token) {
  const [state, dispatch] = useReducer(gameReducer, initialState)
  const [status, setStatus] = useState('connecting')
  const socketRef = useRef(null)

  // Envia uma mensagem se a conexão estiver aberta
  const send = useCallback((message) => {
    const socket = socketRef.current
    if (!socket || socket.readyState !== WebSocket.OPEN) return false
    socket.send(JSON.stringify(message))
    return true
  }, [])

  useEffect(() => {
    if (!roomId || !token) return undefined

    let closedByUs = false
    let failedAttempts = 0
    let retryTimer
    // seq do último evento
    let lastSeq = -1

    function handle(message) {
      const seq = message.payload?.seq

      if (message.type === 'ROOM_STATE' || message.type === 'GAME_STARTED') {
        lastSeq = seq ?? lastSeq
      } else if (SEQUENCED.has(message.type) && seq != null) {
        if (lastSeq < 0 || seq <= lastSeq) return

        // Seq inesperado
        if (seq > lastSeq + 1) {
          send({ type: 'JOIN_ROOM', roomId })
          return
        }
        lastSeq = seq
      }
      dispatch(message)
    }

    function connect() {
      const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
      const socket = new WebSocket(
        `${protocol}//${window.location.host}/ws?token=${encodeURIComponent(token)}`,
      )
      socketRef.current = socket
      let opened = false

      socket.onopen = () => {
        opened = true
        failedAttempts = 0
        lastSeq = -1
        setStatus('open')
        socket.send(JSON.stringify({ type: 'JOIN_ROOM', roomId }))
      }

      socket.onmessage = (event) => {
        try {
          handle(JSON.parse(event.data))
        } catch {
          // Mensagem que não é JSON
        }
      }

      socket.onclose = () => {
        if (closedByUs) return

        if (!opened) failedAttempts += 1

        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
          setStatus('failed')
          return
        }

        setStatus('closed')
        retryTimer = setTimeout(connect, Math.min(1000 * 2 ** failedAttempts, 10000))
      }
    }

    connect()

    return () => {
      closedByUs = true
      clearTimeout(retryTimer)
      socketRef.current?.close()
    }
  }, [roomId, token, send])

  // Tentativa de letra
  const guessLetter = useCallback(
    (letter) => send({ type: 'LETTER_GUESSED', roomId, payload: { letter } }),
    [send, roomId],
  )

  const clearError = useCallback(() => dispatch({ type: 'CLEAR_ERROR' }), [])

  return { ...state, status, guessLetter, clearError }
}
