package com.ferrek27;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class FerreK27ApplicationTests {

    @Test
    void elContextoDeSpringCargaCorrectamente() {
        // Si el contexto, los mapeos JPA y los beans fallan, esta prueba no pasa.
    }
}
