package com.hsamid.bikerental.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;

@Component
@ConfigurationProperties(prefix = "jwt")
@Getter
@Setter
public class JwtProperties {

    private String issuer;
    private Duration accessTokenExpiry;
    private Duration refreshTokenExpiry;
    private String privateKey;
    private String publicKey;

    public PrivateKey getPrivateKey() {
        try {
            String pemContent = privateKey;
            if (!pemContent.contains("-----BEGIN")) {
                pemContent = new String(Base64.getDecoder().decode(privateKey));
            }

            String cleanKey = pemContent
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s", "");

            byte[] keyBytes = Base64.getDecoder().decode(cleanKey);
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePrivate(spec);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse private key", e);
        }
    }

    public PublicKey getPublicKey() {
        try {
            // First decode from base64 if it doesn't contain PEM headers
            String pemContent = publicKey;
            if (!pemContent.contains("-----BEGIN")) {
                // Key is base64-encoded PEM, decode it first
                pemContent = new String(Base64.getDecoder().decode(publicKey));
            }

            // Now remove PEM headers and decode the actual key
            String cleanKey = pemContent
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");

            byte[] keyBytes = Base64.getDecoder().decode(cleanKey);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePublic(spec);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse public key", e);
        }
    }

}
