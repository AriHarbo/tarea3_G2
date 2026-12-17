
package com.example.menu.identity.api;

import com.example.menu.identity.domain.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.stream.Collectors;

/** Exposes the current authenticated session. */
@RestController
@RequestMapping("/api/v1/session")
public class SessionController {

    @GetMapping
    public SessionResponse getSession(
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return new SessionResponse(
                user.username(),
                user.modules(),
                user.permissions().stream()
                        .filter(user::hasPermission)
                        .collect(Collectors.toUnmodifiableSet())
        );
    }
}
