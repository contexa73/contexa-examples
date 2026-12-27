package io.contexa.contexaexampledocuments;

import io.contexa.contexacommon.annotation.EnableAISecurity;
import io.contexa.contexacommon.security.bridge.SecurityMode;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * A document application of a company with its own accounts, sign-in and database. Contexa is added in
 * {@link SecurityMode#SANDBOX}, so all of these stay as they were, and it decides the requests of the methods marked
 * with {@code @Protectable} in {@code ProtectedDocuments}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAISecurity(mode = SecurityMode.SANDBOX)
public class DocumentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocumentsApplication.class, args);
    }
}
