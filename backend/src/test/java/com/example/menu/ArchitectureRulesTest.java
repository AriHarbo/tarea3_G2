package com.example.menu;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies that {@code domain} and {@code application} packages remain completely free of Spring and JPA imports. */
class ArchitectureRulesTest {

    @Test
    void domainAndApplicationLayersDoNotImportSpringOrJpa() throws IOException {
        Path sourceRoot = Path.of("src/main/java/com/example/menu");
        List<String> violations = new ArrayList<>();

        try (Stream<Path> files = Files.walk(sourceRoot)) {
            files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> {
                        String normalized = p.toString().replace('\\', '/');
                        return normalized.contains("/domain/") || normalized.contains("/application/");
                    })
                    .forEach(file -> checkFile(file, violations));
        }

        assertTrue(violations.isEmpty(), "Forbidden Spring/JPA imports found:\n" + String.join("\n", violations));
    }

    private static void checkFile(Path file, List<String> violations) {
        try {
            List<String> lines = Files.readAllLines(file);
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (line.startsWith("import org.springframework.") || line.startsWith("import jakarta.persistence.")) {
                    violations.add(file + ":" + (i + 1) + " -> " + line);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read " + file, e);
        }
    }
}
