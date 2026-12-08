package ec.edu.monster.datos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifica el hash PBKDF2 sembrado en 03. BDD para el usuario MONSTER. */
class RepositorioConversorTest {

    private static final String HASH_MONSTER = "pbkdf2-sha256$210000$K04jJ1IDEYwxQ034c199Ow==$chYr/evjHgHIwuHyfbz+2EbUk5ESnLHQaN+Tz/gzfy0=";

    @Test
    void claveCorrectaCoincide() {
        assertTrue(RepositorioConversor.verificarHash(HASH_MONSTER, "MONSTER9"));
    }

    @Test
    void claveIncorrectaOFormatoInvalidoNoCoinciden() {
        assertFalse(RepositorioConversor.verificarHash(HASH_MONSTER, "MONSTER"));
        assertFalse(RepositorioConversor.verificarHash("texto-plano", "MONSTER9"));
    }
}
