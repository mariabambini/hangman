/*
 * Define as rotas da aplicação e protege as páginas que exigem autenticação.
 * Data última atualização: 12/12/2026
 */

import { Routes, Route, Navigate } from 'react-router'
import LoginPage from './pages/LoginPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'
import HomePage from './pages/HomePage.jsx'
import RoomsPage from './pages/RoomsPage.jsx'
import LobbyPage from './pages/LobbyPage.jsx'
import GamePage from './pages/GamePage.jsx'
import RankingPage from './pages/RankingPage.jsx'
import HistoryPage from './pages/HistoryPage.jsx'
import ProtectedRoute from './auth/ProtectedRoute.jsx'
import GuestRoute from './auth/GuestRoute.jsx'
import CurrentRoomHook from './components/CurrentRoomHook.jsx'

const protectedPage = (page) => <ProtectedRoute>{page}</ProtectedRoute>

function App() {
  return (
    <Routes>
      <Route
        path="/login"
        element={
          <GuestRoute>
            <LoginPage />
          </GuestRoute>
        }
      />
      <Route
        path="/register"
        element={
          <GuestRoute>
            <RegisterPage />
          </GuestRoute>
        }
      />
      <Route path="/" element={<HomePage />} />
      <Route path="/rooms" element={protectedPage(<RoomsPage />)} />
      <Route
        path="/lobby"
        element={protectedPage(
          <CurrentRoomHook>{(roomId) => <LobbyPage roomId={roomId} />}</CurrentRoomHook>,
        )}
      />
      <Route
        path="/game"
        element={protectedPage(
          <CurrentRoomHook>{(roomId) => <GamePage roomId={roomId} />}</CurrentRoomHook>,
        )}
      />
      <Route path="/ranking" element={protectedPage(<RankingPage />)} />
      <Route path="/history" element={protectedPage(<HistoryPage />)} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App
