/*
 * Só deixa ver a página quem está logado; os demais vão para o /login.
 * Data última atualização: 10/12/2026
 */
import { Navigate } from 'react-router'
import { useAuth } from './AuthContext.js'

function ProtectedRoute({ children }) {
  const { token } = useAuth()

  if (!token) {
    return <Navigate to="/login" replace />
  }

  return children
}

export default ProtectedRoute
