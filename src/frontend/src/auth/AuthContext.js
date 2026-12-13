/*
 * Contexto de autenticação e o hook useAuth para acessá-lo.
 * Data última atualização: 10/12/2026
 */
import { createContext, useContext } from 'react'

export const AuthContext = createContext(null)

// Atalho para as telas: const { token, login } = useAuth()
export function useAuth() {
  return useContext(AuthContext)
}
