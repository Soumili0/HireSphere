package com.hiresphere;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Main entry point for the HireSphere backend application.
 * @EnableAsync enables the @Async background tasks used for AI suggestions (NFR-PERF-04a).
 */
@SpringBootApplication
@EnableAsync
public class HireSphereApplication {

    public static void main(String[] args) {
        SpringApplication.run(HireSphereApplication.class, args);
    }
}
