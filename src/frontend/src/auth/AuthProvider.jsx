/*
 * Guarda o token e o usuário logado e oferece login, cadastro e logout.
 * Criado em: 10/12/2026
 */
import { useEffect, useState } from 'react'
import { AuthContext } from './AuthContext.js'
import * as api from '../api/auth.js'

const TOKEN_KEY = 'token'

function AuthProvider({ children }) {
    const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY))
    const [user, setUser] = useState(null)
    // Se há token mas não há usuário, busca os dados
    // pelo /me. Se o token for inválido ou estiver vencido, desloga.
    useEffect(() => {
        if (!token || user) {
            return
        }
        api.getMe(token)
            .then((me) => setUser({ id: me.id, username: me.username }))
            .catch(() => {
                localStorage.removeItem(TOKEN_KEY)
                setToken(null)
            })
    }, [token, user])

    // Guarda o resultado de login/cadastro: { token, userId, username }.
    function saveSession(data) {
        localStorage.setItem(TOKEN_KEY, data.token)
        setToken(data.token)
        setUser({ id: data.userId, username: data.username })
    }

    async function login(username, password) {
        const data = await api.login(username, password)
        saveSession(data)
    }

    async function register(username, password) {
        const data = await api.register(username, password)
        saveSession(data)
    }

    function logout() {
        localStorage.removeItem(TOKEN_KEY)
        setToken(null)
        setUser(null)
    }

    const value = {
        token,
        user,
        setUser,
        login,
        register,
        logout
    }

    return <AuthContext value={value}>{children}</AuthContext>
}

export default AuthProvider