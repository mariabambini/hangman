/*
 * Páginas só para visitantes (login e cadastro); quem já está logado vai para /rooms.
 * Data última atualização: 10/12/2026
 */
import { Navigate } from 'react-router'
import { useAuth } from './AuthContext.js'

function GuestRoute({ children }) {
  const { token } = useAuth()

  if (token) {
    return <Navigate to="/rooms" replace />
  }

  return children
}

export default GuestRoute
