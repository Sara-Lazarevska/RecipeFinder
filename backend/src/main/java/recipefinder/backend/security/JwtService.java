package recipefinder.backend.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final String secret;
    private final long expirationSeconds;
    private final String issuer;
    private byte[] signingKey;

    public JwtService(@Value("${recipefinder.security.jwt.secret}") String secret,
                      @Value("${recipefinder.security.jwt.expiration-seconds:900}") long expirationSeconds,
                      @Value("${recipefinder.security.jwt.issuer:recipefinder-backend}") String issuer) {
        this.secret = secret;
        this.expirationSeconds = expirationSeconds;
        this.issuer = issuer;
    }

    @PostConstruct
    void initialize() {
        // The secret must be long enough for HS256; this keeps local dev simple while still
        // allowing a strong secret to be injected from the environment for real deployments.
        this.signingKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String generateToken(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        Date now = new Date();
        Date expiry = new Date(now.getTime() + (expirationSeconds * 1000L));

        return Jwts.builder()
                .setIssuer(issuer)
                .setSubject(authentication.getName())
                .claim("roles", roles)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(Keys.hmacShaKeyFor(signingKey), SignatureAlgorithm.HS256)
                .compact();
    }

    public String extractUsername(String token) {
        return parseClaims(token).getBody().getSubject();
    }

    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    public List<String> extractRoles(String token) {
        Object roles = parseClaims(token).getBody().get("roles");
        if (roles instanceof List) {
            return ((List<?>) roles).stream().map(String::valueOf).collect(Collectors.toList());
        }
        return java.util.Collections.emptyList();
    }

    private Jws<Claims> parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(signingKey))
                .build()
                .parseClaimsJws(token);
    }
}

