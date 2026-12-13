/*
 * Endpoints de usuários (/api/users).
 * Data última atualização: 09/12/2026
 */
package hangman.user;

import hangman.auth.AuthExceptions;
import hangman.auth.JwtAuthInterceptor;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints HTTP de usuários. Todas as rotas daqui são protegidas pelo
 * JwtAuthInterceptor (exigem token).
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;

    /**
     * Recebe o UserRepository do Spring (injeção pelo construtor).
     */
    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * GET /api/users/me: devolve os dados do usuário dono do token.
     * O id vem do atributo que o JwtAuthInterceptor guardou na requisição.
     * Se o usuário do token não existir mais, responde 401.
     */
    @GetMapping("/me")
    public UserResponse me(@RequestAttribute(JwtAuthInterceptor.USER_ID_ATTRIBUTE) UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(AuthExceptions.InvalidToken::new);
        return new UserResponse(user.getId(), user.getUsername(), user.getCreatedAt());
    }
}
