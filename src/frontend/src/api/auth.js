/*
 * Funções que chamam as rotas de autenticação do backend.
 * Criado em: 10/12/2026
 */

// Faz uma requisição JSON ao backend e devolve o corpo da resposta.
// Se o status não for de sucesso, lança um Error com a mensagem do backend
// (campo "message" do ApiError) ou uma mensagem genérica.
async function request(path, options = {}) {
    const response = await fetch(path, {
        ...options,
        headers: {
            'Content-Type': 'application/json',
            ...options.headers,
        },
    })

    // Lê o corpo como JSON; se não houver corpo ou não for JSON, fica null.
    const data = await response.json().catch(() => null)

    if (!response.ok) {
        throw new Error(data?.message ?? 'Não foi possível falar com o servidor.')
    }
    return data
}

// Autentica o usuário. Devolve { token, userId, username }.
export function login(username, password) {
    return request('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ username, password }),
    })
}

// Registra um usuário e devolve o token, userID e o username
export function register(username, password) {
    return request('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify({ username, password }),
    })
}

// Devolve os dados do usuário dono do token: { id, username, createdAt }.
export function getMe(token) {
    return request('/api/users/me', {
        headers: { Authorization: `Bearer ${token}` },
    })
}