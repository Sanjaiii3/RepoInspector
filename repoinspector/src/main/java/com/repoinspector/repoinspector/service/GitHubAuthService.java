package com.repoinspector.repoinspector.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;


import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

/**
 * Service responsible for GitHub App authentication.
 * Generates short-lived JWTs signed with the App's RSA private key,
 * and exchanges them for per-installation access tokens via the GitHub API.
 */
@Service
public class GitHubAuthService {

    @Value("${github.app.id}")
    private String appId;

    @Value("${github.private.key.path}")
    private String privateKeyPath;

    private final RestTemplate restTemplate;

    public GitHubAuthService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Loads the RSA private key from the classpath PEM file and creates a signed JWT.
     * <ul>
     *   <li>Issued-at (iat): 60 seconds in the past (clock-skew buffer)</li>
     *   <li>Expiry (exp): 10 minutes from now</li>
     *   <li>Issuer (iss): GitHub App ID</li>
     * </ul>
     *
     * @return signed JWT string
     * @throws Exception if the key file cannot be read or the key is malformed
     */
    public String generateJWT() throws Exception {
        RSAPrivateKey privateKey = loadPrivateKey();

        Instant now = Instant.now();
        Date issuedAt = Date.from(now.minusSeconds(60));
        Date expiry   = Date.from(now.plusSeconds(600)); // 10 minutes

        Algorithm algorithm = Algorithm.RSA256(null, privateKey);

        return JWT.create()
                .withIssuer(appId)
                .withIssuedAt(issuedAt)
                .withExpiresAt(expiry)
                .sign(algorithm);
    }

    /**
     * Exchanges a fresh JWT for a GitHub installation access token.
     *
     * @param installationId the GitHub App installation ID
     * @return the installation access token string
     * @throws Exception if JWT generation fails or the GitHub API returns an error
     */
    @SuppressWarnings("unchecked") // safe: GitHub API always returns a JSON object
    public String getInstallationToken(long installationId) throws Exception {
        String jwt = generateJWT();

        String url = "https://api.github.com/app/installations/" + installationId + "/access_tokens";

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + jwt);
        headers.set("Accept", "application/vnd.github+json");

        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                (Class<Map<String, Object>>) (Class<?>) Map.class
        );

        Map<String, Object> body = response.getBody();
        if (body == null || !body.containsKey("token")) {
            throw new IllegalStateException(
                    "GitHub API did not return a token. Response body: " + body);
        }

        return (String) body.get("token");
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Reads the PEM file from the classpath, strips the PEM headers/footers,
     * and constructs an {@link RSAPrivateKey} from the Base64-decoded DER bytes.
     */
    private RSAPrivateKey loadPrivateKey() throws Exception {
        ClassPathResource resource = new ClassPathResource(privateKeyPath);
        String pem = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        // Strip PEM envelope lines and all whitespace
        String base64 = pem
                .replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");

        byte[] derBytes = Base64.getDecoder().decode(base64);
        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(derBytes);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        return (RSAPrivateKey) keyFactory.generatePrivate(keySpec);
    }
}
