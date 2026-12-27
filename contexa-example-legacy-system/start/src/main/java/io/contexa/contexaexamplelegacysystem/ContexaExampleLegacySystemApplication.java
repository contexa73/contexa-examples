package io.contexa.contexaexamplelegacysystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** An application that signs its users in with a servlet filter of its own, without Spring Security. */
@SpringBootApplication
public class ContexaExampleLegacySystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContexaExampleLegacySystemApplication.class, args);
    }
}
