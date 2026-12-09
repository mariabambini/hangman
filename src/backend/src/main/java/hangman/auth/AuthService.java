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
     * Se o username já existir lança {@link UsernameAlreadyExistsException}.
     *
     * @param request username e senha enviados pelo cliente
     * @return o token, o id e o username do usuário criado
     */
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new UsernameAlreadyExistsException(request.username());
        }
        String hash = passwordEncoder.encode(request.password());
        User user = new User(request.username(), hash);
        User saved;
        try {
            saved = userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            throw new UsernameAlreadyExistsException(request.username());
        }
        String token = jwtService.generateToken(saved.getId());
        return new AuthResponse(token, saved.getId(), saved.getUsername());
    }

    /**
     * Autentica um usuário e gera o token. Usuário inexistente e senha errada
     * lançam a mesma {@link InvalidCredentialsException}.
     *
     * @param request username e senha enviados pelo cliente
     * @return o token, o id e o username do usuário autenticado
     */
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        String token = jwtService.generateToken(user.getId());
        return new AuthResponse(token, user.getId(), user.getUsername());
    }
}