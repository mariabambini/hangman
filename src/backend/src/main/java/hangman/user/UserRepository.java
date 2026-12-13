/*
 * Acesso ao banco para a entidade User.
 * Data última atualização: 09/12/2026
 */
package hangman.user;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositório de usuários. O Spring Data gera a implementação sozinho: os
 * métodos básicos (save, findById...) vêm do JpaRepository, e as consultas
 * abaixo são montadas a partir do nome de cada método.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Busca um usuário pelo username.
     *
     * @return o usuário, ou {@code Optional.empty()} se não existir
     */
    Optional<User> findByUsername(String username);

    /**
     * Informa se já existe um usuário com esse username.
     */
    boolean existsByUsername(String username);
}
