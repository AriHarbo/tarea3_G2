package com.example.menu.shared;

import com.example.menu.shared.error.CodedException;
import com.example.menu.shared.error.ErrorCode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.UUID;

/**
 * Style guide of the project: shows how classes are named and written.
 * It is not part of the application (it is not a Spring bean) and may be deleted when done.
 *
 * <p>Format: 4-space indentation, lines of up to 120 characters, short Javadoc and comments,
 * identifiers in English. Classes with Spring or JPA annotations are shown only in comments
 * so that this file is not registered in the application.
 */
public final class NotationExample {

    /** Constants: UPPER_CASE_WITH_UNDERSCORES. */
    private static final int MAX_NAME_LENGTH = 80;

    /** Query with a named parameter (:code). Never concatenate values into the query text. */
    private static final String FIND_BY_CODE_QUERY =
            "select g from GadgetEntity g where g.code = :code and g.isActive = true";

    private static final Logger log = LoggerFactory.getLogger(NotationExample.class);

    private NotationExample() {}

    // ---------------------------------------------------------------------------------------------
    // infrastructure/web: the controller only receives the request, calls the use case and responds.
    // In real code:
    //   @RestController
    //   @RequestMapping("/api/v1/gadgets")
    //   public class GadgetController {
    //       private final GetGadgetUseCase getGadget;              // constructor injection
    //
    //       @GetMapping("/{code}")
    //       public GadgetResponse get(@PathVariable String code) { // method name starts with a verb
    //           return getGadget.execute(code);
    //       }
    //
    //       @PostMapping
    //       public GadgetResponse create(@Valid @RequestBody GadgetRequest request) { ... }
    //   }
    // ---------------------------------------------------------------------------------------------

    /** Request: a record with validation annotations; the controller receives it with @Valid. */
    public record GadgetRequest(
            @NotBlank @Size(max = MAX_NAME_LENGTH) String name,
            @NotBlank String code,
            @Nullable String note) { // @Nullable: the field is optional and may be null
    }

    /** Response: a record. Every component that can be null carries @Nullable. */
    public record GadgetResponse(UUID id, String code, String name, @Nullable String note) {}

    /** Business exception: implements CodedException and says which ErrorCode it is answered with (here, 404). */
    public static class GadgetNotFoundException extends RuntimeException implements CodedException {

        public GadgetNotFoundException(String code) {
            super("Gadget not found: " + code); // the message is English and safe to show
        }

        @Override
        public ErrorCode errorCode() {
            return ErrorCode.NOT_FOUND;
        }
    }

    // ---------------------------------------------------------------------------------------------
    // domain: port (interface) the use case needs; it knows nothing of JPA or Spring.
    // ---------------------------------------------------------------------------------------------

    /** Port: implemented by the infrastructure adapter. */
    public interface GadgetRepository {

        Optional<GadgetResponse> findByCode(String code);
    }

    // ---------------------------------------------------------------------------------------------
    // application: use case free of Spring. It validates and orchestrates; the port comes in by constructor.
    // ---------------------------------------------------------------------------------------------

    /** Use case: the name is verb + noun + UseCase. */
    public static class GetGadgetUseCase {

        private final GadgetRepository gadgets;

        public GetGadgetUseCase(GadgetRepository gadgets) {
            this.gadgets = gadgets;
        }

        public GadgetResponse execute(String code) {
            // Business validation in the use case or the domain: IllegalArgumentException
            // is answered as VALIDATION_FAILED (400).
            if (code == null || code.isBlank()) {
                throw new IllegalArgumentException("code is required");
            }
            boolean isKnownCode = code.length() <= MAX_NAME_LENGTH; // booleans: is / has
            if (!isKnownCode) {
                throw new IllegalArgumentException("code is too long");
            }

            // Log technical data only. Never log passwords, tokens or personal data.
            log.debug("Looking up gadget, codeLength={}", code.length());

            return gadgets.findByCode(code).orElseThrow(() -> new GadgetNotFoundException(code));
        }
    }

    // ---------------------------------------------------------------------------------------------
    // infrastructure/persistence: adapter, JPA entity and Spring Data repository.
    // ---------------------------------------------------------------------------------------------

    /** Adapter: implements the port using the Spring Data repository (the real one carries @Repository or @Component). */
    public static class GadgetRepositoryAdapter implements GadgetRepository {

        // private final SpringDataGadgetRepository repository;   // constructor injection

        @Override
        public Optional<GadgetResponse> findByCode(String code) {
            // return repository.findByCode(code).map(this::toResponse);
            return Optional.empty();
        }

        /** Conversion methods also start with a verb. */
        GadgetResponse toResponse(UUID id, String code, String name, @Nullable String note) {
            return new GadgetResponse(id, code, name, note);
        }
    }

    // Entity (read-only: no setters and no methods that change data). In real code:
    //   @Entity
    //   @Table(name = "gadgets")
    //   public class GadgetEntity {
    //       @Id private UUID id;
    //       @Column(nullable = false) private String code;
    //       @Column(name = "is_active") private boolean isActive;   // columns in snake_case
    //       protected GadgetEntity() {}                              // constructor for JPA
    //   }
    //
    // Spring Data repository (its own top-level file):
    //   public interface SpringDataGadgetRepository extends JpaRepository<GadgetEntity, UUID> {
    //       @Query(FIND_BY_CODE_QUERY)
    //       Optional<GadgetEntity> findByCode(@Param("code") String code);
    //   }
}
