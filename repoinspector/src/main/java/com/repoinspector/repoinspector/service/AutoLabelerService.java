package com.repoinspector.repoinspector.service;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * Determines and applies GitHub labels to newly opened issues automatically.
 * Uses {@link GitHubAuthService} to obtain an installation access token and
 * the GitHub Labels API to POST the chosen label onto the issue.
 */
@Service
public class AutoLabelerService {

    private final GitHubAuthService gitHubAuthService;
    private final RestTemplate restTemplate;

    public AutoLabelerService(GitHubAuthService gitHubAuthService,
                              RestTemplate restTemplate) {
        this.gitHubAuthService = gitHubAuthService;
        this.restTemplate      = restTemplate;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Label determination
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Determines the appropriate label for an issue based on keyword matching.
     * The check is case-insensitive and covers both the title and body.
     *
     * <ul>
     *   <li>"bug", "crash", "error", "broken" → "Critical Bug"</li>
     *   <li>"beginner", "good first", "easy"  → "Good First Issue"</li>
     *   <li>anything else                      → "Enhancement"</li>
     * </ul>
     *
     * @param title issue title (should not be null)
     * @param body  issue body (may be null)
     * @return the label string to apply
     */
    public String determineLabel(String title, String body) {
        // Combine title + body into a single lowercase string for matching.
        // Guard against null body gracefully.
        String combined = (title == null ? "" : title)
                + " "
                + (body == null ? "" : body);
        combined = combined.toLowerCase();

        if (combined.contains("bug")
                || combined.contains("crash")
                || combined.contains("error")
                || combined.contains("broken")) {
            return "Critical Bug";
        }

        if (combined.contains("beginner")
                || combined.contains("good first")
                || combined.contains("easy")) {
            return "Good First Issue";
        }

        return "Enhancement";
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Label application
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Applies a label to a GitHub issue via the GitHub REST API.
     * Failures are caught and logged so they never crash the calling request.
     *
     * @param installationId GitHub App installation ID (used to obtain an access token)
     * @param owner          repository owner login
     * @param repo           repository name
     * @param issueNumber    number of the issue to label
     * @param label          label string to apply
     */
    public void applyLabel(long installationId,
                           String owner,
                           String repo,
                           int issueNumber,
                           String label) {
        try {
            // Obtain a short-lived installation access token
            String token = gitHubAuthService.getInstallationToken(installationId);

            // Build request headers
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + token);
            headers.set("Accept", "application/vnd.github+json");
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Build JSON body:  {"labels": ["<label>"]}
            Map<String, Object> requestBody = Map.of("labels", List.of(label));

            HttpEntity<Map<String, Object>> requestEntity =
                    new HttpEntity<>(requestBody, headers);

            String url = "https://api.github.com/repos/"
                    + owner + "/" + repo
                    + "/issues/" + issueNumber + "/labels";

            restTemplate.exchange(url, HttpMethod.POST, requestEntity, String.class);

            System.out.println("Label '" + label + "' applied to issue #" + issueNumber);

        } catch (Exception e) {
            System.err.println("Failed to apply label '" + label
                    + "' to issue #" + issueNumber + ": " + e.getMessage());
        }
    }
}
