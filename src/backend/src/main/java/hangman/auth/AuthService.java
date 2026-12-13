/*
 * Regras de cadastro e login de usuários.
 * Data última atualização: 09/12/2026
 */
package hangman.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import hangman.user.User;
import hangman.user.UserRepository;

/**
 * Regras de negócio de autenticação: cadastro e login de usuários.
 */
@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Recebe as dependências do Spring (injeção pelo construtor): o repositório
     * de usuários, o codificador de senhas (BCrypt) e o serviço de tokens.
     */
    public AuthService(UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Cadastra um novo usuário. A senha é guardada apenas como hash (BCrypt).
     * Se o username já existir lança {@link AuthExceptions.UsernameAlreadyExists}.
     *
     * @param request username e senha enviados pelo cliente
     * @return o token, o id e o username do usuário criado
     */
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new AuthExceptions.UsernameAlreadyExists(request.username());
        }
        String hash = passwordEncoder.encode(request.password());
        User user = new User(request.username(), hash);
        User saved;
        try {
            saved = userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            throw new AuthExceptions.UsernameAlreadyExists(request.username());
        }
        String token = jwtService.generateToken(saved.getId());
        return new AuthDtos.AuthResponse(token, saved.getId(), saved.getUsername());
    }

    /**
     * Autentica um usuário e gera o token. Usuário inexistente e senha errada
     * lançam a mesma {@link AuthExceptions.InvalidCredentials}.
     *
     * @param request username e senha enviados pelo cliente
     * @return o token, o id e o username do usuário autenticado
     */
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(AuthExceptions.InvalidCredentials::new);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new AuthExceptions.InvalidCredentials();
        }
        String token = jwtService.generateToken(user.getId());
        return new AuthDtos.AuthResponse(token, user.getId(), user.getUsername());
    }
}
