package com.project.lms.modules.auth.infrastructure;

import com.project.lms.modules.user.domain.User;
import com.project.lms.shared.config.SecurityProperties;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.enums.TokenType;
import com.project.lms.shared.exceptions.AppException;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

import static com.project.lms.shared.enums.TokenType.REFRESH_TOKEN;
import static com.project.lms.shared.enums.TokenType.RESET_TOKEN;

@Component
@Log4j2
@RequiredArgsConstructor
public class JwtTokenUtils {

    private final SecurityProperties securityProperties;

    private SecretKey accessTokenKey;
    private SecretKey refreshTokenKey;
    private SecretKey resetTokenKey;

    @PostConstruct
    public void init() {
        // For now, we'll use the same secret key for all token types
        // In production, you might want different keys for each type
        String secretKey = securityProperties.getJwt().getSecretKey();
        this.accessTokenKey = decodeKey(secretKey, TokenType.ACCESS_TOKEN);
        this.refreshTokenKey = decodeKey(secretKey, REFRESH_TOKEN);
        this.resetTokenKey = decodeKey(secretKey, RESET_TOKEN);
    }

    private SecretKey decodeKey(String base64Key, TokenType type) {
        byte[] keyBytes = Decoders.BASE64.decode(base64Key);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT " + type.name() + " must be at least 32 bytes (256 bits) for HS256");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private SecretKey getKey(TokenType type) {
        return switch (type) {
            case ACCESS_TOKEN -> accessTokenKey;
            case REFRESH_TOKEN -> refreshTokenKey;
            case RESET_TOKEN -> resetTokenKey;
            default -> throw new AppException(ErrorCode.INVALID_TOKEN_TYPE);
        };
    }

    public String generateToken(User user) {
        return buildToken(user, securityProperties.getJwt().getAccessTokenExpirationInMillis(), getKey(TokenType.ACCESS_TOKEN));
    }

    public String generateRefreshToken(User user) {
        return buildToken(user, securityProperties.getJwt().getRefreshTokenExpirationInMillis(), getKey(REFRESH_TOKEN));
    }

    public String generateResetToken(User user) {
        // Using refresh token expiration for reset tokens (you can add a separate config if needed)
        return buildToken(user, securityProperties.getJwt().getRefreshTokenExpirationInMillis(), getKey(RESET_TOKEN));
    }

    private String buildToken(User user, long validityMillis, SecretKey key) {
        try {
            long nowMillis = System.currentTimeMillis();
            SecurityProperties.Jwt jwtConfig = securityProperties.getJwt();

            return Jwts.builder()
                    .claim("userId", user.getId())
                    .claim("username", user.getUsername())
                    .claim("email", user.getEmail())
                    .claim("fullName", user.getFullName())
                    .claim("role", user.getRole().getName())
                    .subject(user.getEmail())
                    .issuer(jwtConfig.getIssuer())
                    .audience().add(jwtConfig.getAudience()).and()
                    .issuedAt(new Date(nowMillis))
                    .expiration(new Date(nowMillis + validityMillis))
                    .signWith(key, Jwts.SIG.HS256)
                    .compact();
        } catch (Exception e) {
            log.error("Error generating token: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    public Claims extractAllClaims(String token, TokenType type) {
        try {
            return Jwts.parser()
                    .verifyWith(getKey(type))  // Changed from decryptWith
                    .build()
                    .parseSignedClaims(cleanToken(token))
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new AppException(ErrorCode.TOKEN_EXPIRED);
        } catch (MalformedJwtException | UnsupportedJwtException | IllegalArgumentException e) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
    }

    public Long extractUserId(String token, TokenType type) {
        return extractAllClaims(token, type).get("userId", Long.class);
    }

    public String extractEmail(String token, TokenType type) {
        return extractAllClaims(token, type).getSubject();
    }

    public boolean validateToken(String token, User user, TokenType type) {
        String email = extractEmail(token, type);
        return user.getEmail().equals(email) && !isTokenExpired(token, type);
    }

    public boolean isTokenExpired(String token, TokenType type) {
        return extractAllClaims(token, type).getExpiration().before(new Date());
    }

    private String cleanToken(String token) {
        if (token != null && token.startsWith("Bearer ")) {
            return token.substring(7);
        }
        return token;
    }
}