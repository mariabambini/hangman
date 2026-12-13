/*
 * Entidade do usuário (tabela users).
 * Data última atualização: 09/12/2026
 */
package hangman.user;

import jakarta.persistence.*;
import java.util.UUID;
import java.time.Instant;

/**
 * Usuário cadastrado, mapeado para a tabela {@code users}. A senha é guardada
 * só como hash.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Construtor exigido pelo JPA/Hibernate para instanciar a entidade ao
     * carregá-la do banco. É {@code protected} para não ser usado diretamente;
     * para criar um usuário, use {@link #User(String, String)}.
     */
    protected User() {
    }

    /**
     * Cria um novo usuário. O id é gerado pelo banco ao salvar, e a data de
     * criação é preenchida com o instante atual.
     *
     * @param username     nome de usuário
     * @param passwordHash hash da senha (BCrypt), nunca a senha em texto puro
     */
    public User(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.createdAt = Instant.now();
    }

    
    public UUID getId() {
        return id;
    }
    
    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }

}
