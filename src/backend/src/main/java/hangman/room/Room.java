/*
 * Define a entidade persistida e as regras básicas de uma sala.
 * Data última atualização: 09/12/2026
 */

package hangman.room;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import hangman.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "rooms")

/* Representa uma sala persistida, seu proprietário e seus participantes. */
public class Room {
    public static final int DEFAULT_MAX_PLAYERS = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 50)
    private String name;

    @ManyToOne(optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToMany
    @JoinTable(
            name = "room_players",
            joinColumns = @JoinColumn(name = "room_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    private Set<User> participants = new LinkedHashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.WAITING;

    @Column(name = "max_players", nullable = false)
    private int maxPlayers = DEFAULT_MAX_PLAYERS;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private long version;

    /* Permite que o JPA reconstrua a entidade sem usá-la diretamente. */
    protected Room() {
    }

    /* Cria uma sala com o usuário autenticado como primeiro participante. */
    public Room(String name, User owner) {
        this.name = name;
        this.owner = owner;
        this.createdAt = Instant.now();
        this.participants.add(owner);
    }

    /* Atualiza o status conforme a quantidade de participantes e a capacidade. */ 
    public void updateStatus() {
        if (participants.isEmpty()) {
            status = RoomStatus.CLOSED;
        } else if (participants.size() >= maxPlayers) {
            status = RoomStatus.FULL;
        } else {
            status = RoomStatus.WAITING;
        }
    }

    /* Retorna o identificador único da sala. */ 
    public UUID getId() {
        return id;
    }

    /* Retorna o nome configurado para a sala. */ 
    public String getName() {
        return name;
    }

    /* Retorna o proprietário atual da sala. */ 
    public User getOwner() {
        return owner;
    }

    /* Altera o proprietário quando o anterior deixa a sala. */ 
    public void setOwner(User owner) {
        this.owner = owner;
    }

    /* Retorna os usuários participantes da sala. */ 
    public Set<User> getParticipants() {
        return participants;
    }

    /* Retorna o status atual da sala. */ 
    public RoomStatus getStatus() {
        return status;
    }

    /* Retorna a capacidade máxima configurada para a sala. */ 
    public int getMaxPlayers() {
        return maxPlayers;
    }

    /* Retorna a data e hora de criação da sala. */ 
    public Instant getCreatedAt() {
        return createdAt;
    }
}
