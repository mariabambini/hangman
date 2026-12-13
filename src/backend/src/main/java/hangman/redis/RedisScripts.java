/*
 * Carregamento dos scripts Lua do Redis
 * Data última atualização: 10/12/2026
 */
package hangman.redis;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * Scripts Lua carregados do classpath
 */
@Component
public class RedisScripts {

    /** Cria a sala e insere o criador nela */
    public final RedisScript<String> createRoom = load("create_room");

    /** Entra na sala */
    public final RedisScript<String> join = load("join");

    /** Sai da sala, trocando o criador se preciso e eliminando o jogador da partida */
    public final RedisScript<String> leave = load("leave");

    /** Inicia a partida com a palavra sorteada */
    public final RedisScript<String> start = load("start");

    /** Processa uma tentativa de letra */
    public final RedisScript<String> guess = load("guess");

    /** Lê sala, jogadores e partida, sem revelar a palavra da partida */
    public final RedisScript<String> snapshot = load("snapshot");

    /** Carrega um script em Lua */
    private static RedisScript<String> load(String name) {
        DefaultRedisScript<String> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("redis/" + name + ".lua"));
        script.setResultType(String.class);

        return script;
    }
}
