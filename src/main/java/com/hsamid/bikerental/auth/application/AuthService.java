package com.hsamid.bikerental.auth.application;

import com.hsamid.bikerental.auth.domain.RefreshToken;
import com.hsamid.bikerental.auth.domain.RefreshTokenClaims;
import com.hsamid.bikerental.auth.domain.RefreshTokenData;
import com.hsamid.bikerental.auth.exception.*;
import com.hsamid.bikerental.auth.repository.RefreshTokenRepository;
import com.hsamid.bikerental.common.security.EncodePassword;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.query.readmodel.UserCredential;
import com.hsamid.bikerental.user.query.readmodel.UserReadModel;
import com.hsamid.bikerental.user.query.repository.UserCredentialRepository;
import com.hsamid.bikerental.user.query.repository.UserReadRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@Slf4j
public class AuthService {

    private final JwtTokenService jwtTokenService;
    private final EncodePassword passwordEncoder;
    private final UserReadRepository userReadRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthService(JwtTokenService jwtTokenService,
                       EncodePassword passwordEncoder,
                       UserReadRepository userReadRepository,
                       UserCredentialRepository userCredentialRepository,
                       RefreshTokenRepository refreshTokenRepository) {
        this.jwtTokenService = jwtTokenService;
        this.passwordEncoder = passwordEncoder;
        this.userReadRepository = userReadRepository;
        this.userCredentialRepository = userCredentialRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    public LoginResponse login(
            String email,
            String password,
            String ipAddress,
            String userAgent
    ) {
        log.info("Processing login request [ipAddress={}]", ipAddress);

        UserReadModel user = userReadRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("Login failed: user not found [ipAddress={}]", ipAddress);
                    return new InvalidCredentialsException();
                });

        validateAccountStatus(user);

        UserCredential userCredential = userCredentialRepository.findByUserId(user.getUserId())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(password, userCredential.getPasswordHash())) {
            log.warn("Login failed: invalid password [userId={}, ipAddress={}]", user.getUserId(), ipAddress);
            throw new InvalidCredentialsException();
        }

        List<UserRole> roles = user.getRoles();
        String accessToken = jwtTokenService.generateAccessToken(user.getUserId(), user.getEmail(), roles);
        RefreshTokenData refreshTokenData = jwtTokenService.generateRefreshToken(user.getUserId());

        RefreshToken refreshToken = RefreshToken.builder()
                .userId(user.getUserId())
                .tokenId(refreshTokenData.tokenId())
                .tokenHash(refreshTokenData.tokenHash())
                .expiresAt(LocalDateTime.ofInstant(refreshTokenData.expiresAt(), ZoneOffset.UTC))
                .ipAddress(ipAddress)
                .issuedAt(LocalDateTime.now())
                .userAgent(userAgent)
                .build();

        refreshTokenRepository.save(refreshToken);

        log.info("Login successful [userId={}, ipAddress={}, roles={}]", user.getUserId(), ipAddress, roles);

        return new LoginResponse(
                accessToken,
                refreshTokenData.token(),
                user.getUserId(),
                user.getEmail(),
                roles
        );
    }

    public RefreshTokenResponse refreshAccessToken(String refreshTokenJwt, String ipAddress) {
        log.info("Processing token refresh request [ipAddress={}]", ipAddress);

        RefreshTokenClaims claims = jwtTokenService.validateRefreshToken(refreshTokenJwt);
        String tokenId = claims.tokenId();
        String userId = claims.userId();

        RefreshToken storedToken = refreshTokenRepository.findByTokenId(tokenId)
                .orElseThrow(() -> {
                    log.warn("Token refresh failed: token not found [userId={}, ipAddress={}]", userId, ipAddress);
                    return new RefreshTokenNotFoundException();
                });

        String providedTokenHash = jwtTokenService.hashToken(refreshTokenJwt);
        if (!storedToken.getTokenHash().equals(providedTokenHash)) {
            log.warn("Token refresh failed: invalid token hash [userId={}, ipAddress={}]", userId, ipAddress);
            throw new InvalidCredentialsException();
        }

        if (storedToken.isExpired()) {
            log.warn("Token refresh failed: token expired [userId={}, ipAddress={}]", userId, ipAddress);
            throw new RefreshTokenExpiredException();
        }

        if (storedToken.isRevoked()) {
            log.warn("Token refresh failed: token revoked [userId={}, ipAddress={}]", userId, ipAddress);
            throw new RefreshTokenRevokedException();
        }

        if (storedToken.getRotatedToTokenId() != null) {
            log.error("Token reuse attack detected - revoking all tokens [userId={}, ipAddress={}]", userId, ipAddress);
            refreshTokenRepository.revokeAllByUserId(userId);
            throw new RefreshTokenAlreadyUsedException();
        }

        UserReadModel user = userReadRepository.findById(userId)
                .orElseThrow(InvalidCredentialsException::new);
        List<UserRole> roles = user.getRoles();

        String newAccessToken = jwtTokenService.generateAccessToken(userId, user.getEmail(), roles);
        RefreshTokenData newRefreshTokenData = jwtTokenService.generateRefreshToken(userId);

        storedToken.markAsRotated(newRefreshTokenData.tokenId());
        refreshTokenRepository.save(storedToken);

        RefreshToken newRefreshToken = RefreshToken.builder()
                .userId(userId)
                .tokenId(newRefreshTokenData.tokenId())
                .tokenHash(newRefreshTokenData.tokenHash())
                .expiresAt(LocalDateTime.ofInstant(newRefreshTokenData.expiresAt(), ZoneOffset.UTC))
                .ipAddress(ipAddress)
                .issuedAt(LocalDateTime.now(ZoneOffset.UTC))
                .userAgent(storedToken.getUserAgent())
                .build();

        refreshTokenRepository.save(newRefreshToken);

        log.info("Token refresh successful [userId={}, ipAddress={}]", userId, ipAddress);

        return new RefreshTokenResponse(newAccessToken, newRefreshTokenData.token());
    }

    public void logout(String refreshTokenJwt) {
        log.info("Processing logout request");

        RefreshTokenClaims claims = jwtTokenService.validateRefreshToken(refreshTokenJwt);
        String tokenId = claims.tokenId();
        String userId = claims.userId();

        RefreshToken storedToken = refreshTokenRepository.findByTokenId(tokenId)
                .orElseThrow(InvalidCredentialsException::new);

        // Validate token hash to prevent unauthorized revocation
        String providedTokenHash = jwtTokenService.hashToken(refreshTokenJwt);
        if (!storedToken.getTokenHash().equals(providedTokenHash)) {
            log.warn("Logout attempt with invalid token hash [userId={}]", userId);
            throw new InvalidCredentialsException();
        }

        if (storedToken.isRevoked()) {
            log.warn("Logout attempt with already revoked token [userId={}]", userId);
            throw new RefreshTokenRevokedException();
        }

        storedToken.revoke();
        refreshTokenRepository.save(storedToken);

        log.info("User logged out successfully [userId={}]", userId);
    }

    public record LoginResponse(
            String accessToken,
            String refreshToken,
            String userId,
            String email,
            List<UserRole> roles

    ) {}

    public record RefreshTokenResponse(String accessToken, String refreshToken) {}


    private void validateAccountStatus(UserReadModel user) {
        if (UserStatus.NOT_VERIFIED.equals(user.getStatus())) {
            log.warn("Login failed: account not verified [userId={}]", user.getUserId());
            throw new AccountNotVerifiedException();
        }
        if (UserStatus.SUSPENDED.equals(user.getStatus())) {
            log.warn("Login failed: account suspended [userId={}]", user.getUserId());
            throw new AccountSuspendedException();
        }
    }

}
