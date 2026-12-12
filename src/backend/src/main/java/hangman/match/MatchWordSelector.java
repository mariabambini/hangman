/*
 * Seleciona palavras da lista compilada para as partidas.
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.io.IOException;
import java.io.InputStream;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/** Carrega a lista JSON uma vez e sorteia palavras sem acessar serviços externos. */
@Component
public class MatchWordSelector {
    private static final String WORDS_RESOURCE = "data/hangman-words.json";

    private final List<String> words;
    private final SecureRandom random = new SecureRandom();

    /** Lê e valida a lista local usada durante a execução do jogo. */
    public MatchWordSelector(JsonMapper json) {
        try (InputStream input = new ClassPathResource(WORDS_RESOURCE).getInputStream()) {
            String[] loadedWords = json.readValue(input, String[].class);
            if (loadedWords.length == 0 || Arrays.stream(loadedWords).anyMatch(word ->
                    word == null || !word.matches("[A-Z]{2,50}"))) {
                throw new IllegalStateException("A lista de palavras da forca está vazia ou inválida");
            }
            this.words = List.of(loadedWords);
        } catch (IOException exception) {
            throw new IllegalStateException("Não foi possível carregar " + WORDS_RESOURCE, exception);
        }
    }

    /** Retorna uma palavra aleatória da lista carregada em memória. */
    public String select() {
        return words.get(random.nextInt(words.size()));
    }
}
