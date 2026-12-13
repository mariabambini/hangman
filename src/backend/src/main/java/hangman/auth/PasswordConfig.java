/*
 * Configura o codificador de senhas (BCrypt).
 * Data última atualização: 09/12/2026
 */
package hangman.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configuração do codificador de senhas usado no cadastro e no login.
 */
@Configuration
public class PasswordConfig {

    /**
     * Cria o {@link PasswordEncoder} (BCrypt) que o Spring injeta no
     * AuthService para gerar e conferir os hashes das senhas.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
