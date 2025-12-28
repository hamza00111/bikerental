package com.hsamid.bikerental.user.query.api;

import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.query.readmodel.UserReadModel;
import com.hsamid.bikerental.user.query.repository.UserReadRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Slf4j
public class UserQueryController {

    private static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.user-v1+json";

    private final UserReadRepository userReadRepository;

    public UserQueryController(UserReadRepository userReadRepository) {
        this.userReadRepository = userReadRepository;
    }

    @GetMapping(value = "/{id}", produces = MEDIA_TYPE_V1)
    public ResponseEntity<UserSummaryResponse> getUserById(@PathVariable String id) {
        log.info("Querying user: {}", id);
        return userReadRepository.findByUserId(id)
                .map(user -> {
                    log.info("Found user: {}", id);
                    return ResponseEntity.ok(UserSummaryResponse.from(user));
                })
                .orElseGet(() -> {
                    log.warn("User not found: {}", id);
                    return ResponseEntity.notFound().build();
                });
    }

    public record UserSummaryResponse(
            String userId,
            String firstName,
            String lastName,
            String email,
            UserStatus status
    ) {
        static UserSummaryResponse from(UserReadModel user) {
            return new UserSummaryResponse(user.getUserId(),
                    user.getFirstName(),
                    user.getLastName(),
                    user.getEmail(),
                    user.getStatus());
        }
    }
}
