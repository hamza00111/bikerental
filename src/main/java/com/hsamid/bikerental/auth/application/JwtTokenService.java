package com.hsamid.bikerental.auth.application;

import com.hsamid.bikerental.auth.config.JwtProperties;
import com.hsamid.bikerental.auth.domain.AccessTokenClaims;
import com.hsamid.bikerental.auth.domain.RefreshTokenClaims;
import com.hsamid.bikerental.auth.domain.RefreshTokenData;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtTokenService {

    private final JwtProperties jwtProperties;

    public JwtTokenService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    public String generateAccessToken(String userId, String email, List<UserRole> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plus(jwtProperties.getAccessTokenExpiry());

        List<String> roleStrings = roles.stream()
                .map(UserRole::name)
                .toList();

        return Jwts.builder()
                .subject(userId)
                .claim("email", email)
                .claim("roles", roleStrings)
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(jwtProperties.getPrivateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public RefreshTokenData generateRefreshToken(String userId) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(jwtProperties.getRefreshTokenExpiry());
        String tokenId = UUID.randomUUID().toString();

        String token = Jwts.builder()
                .subject(userId)
                .id(tokenId)
                .claim("type", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(jwtProperties.getPrivateKey(), Jwts.SIG.RS256)
                .compact();

        String tokenHash = hashToken(token);

        return new RefreshTokenData(tokenId, token, tokenHash, expiresAt);
    }

    public AccessTokenClaims validateAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(jwtProperties.getPublicKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String type = claims.get("type", String.class);
        if (!"access".equals(type)) {
            throw new IllegalArgumentException("Invalid token type");
        }

        String userId = claims.getSubject();
        String email = claims.get("email", String.class);

        @SuppressWarnings("unchecked")
        List<String> roleStrings = claims.get("roles", List.class);

        List<UserRole> roles = roleStrings.stream()
                .map(UserRole::valueOf)
                .toList();

        return new AccessTokenClaims(userId, email, roles);
    }

    public RefreshTokenClaims validateRefreshToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(jwtProperties.getPublicKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String type = claims.get("type", String.class);
        if (!"refresh".equals(type)) {
            throw new IllegalArgumentException("Invalid token type");
        }

        String userId = claims.getSubject();
        String tokenId = claims.getId();

        return new RefreshTokenClaims(tokenId, userId);
    }

    public String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

}
