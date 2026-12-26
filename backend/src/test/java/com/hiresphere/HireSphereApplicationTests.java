package com.hiresphere;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test that the Spring application context loads successfully.
 *
 * <p>Core services (matching, scoring, authentication) shall have automated
 * tests with a target of at least 60% line coverage (NFR-MNT-03).
 */
@SpringBootTest
class HireSphereApplicationTests {

    @Test
    void contextLoads() {
    }
}
