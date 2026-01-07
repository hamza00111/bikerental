package com.hsamid.bikerental.auth.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "refresh_tokens")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {

    @Id
    private String tokenId;

    @Indexed(name = "user_id_index")
    private String userId;

    private String tokenHash;

    @Indexed(expireAfter = "0", name = "expires_at_index")
    protected LocalDateTime expiresAt;

    private boolean revoked;

    private String rotatedToTokenId;

    private String ipAddress;

    private String userAgent;

    private LocalDateTime issuedAt;

    public boolean isExpired() {
        return expiresAt.isBefore(LocalDateTime.now());
    }

    public boolean isActive() {
        return !revoked && !isExpired() && rotatedToTokenId == null;
    }

    public void markAsRotated(String newTokenId) {
        this.rotatedToTokenId = newTokenId;
        revoke();
    }

    public void revoke() {
        this.revoked = true;
    }
}
