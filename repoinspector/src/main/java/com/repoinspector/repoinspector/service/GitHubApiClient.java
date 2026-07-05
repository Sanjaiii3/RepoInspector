package com.repoinspector.repoinspector.service;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class GitHubApiClient {

    private final GitHubAuthService gitHubAuthService;
    private final RestTemplate restTemplate;

    public GitHubApiClient(GitHubAuthService gitHubAuthService, RestTemplate restTemplate) {
        this.gitHubAuthService = gitHubAuthService;
        this.restTemplate = restTemplate;
    }

    /**
     * Adds a comment to a GitHub issue.
     */
    public void addComment(String repoOwner, String repoName, int issueNumber, String comment) {
        try {
            long installationId = getInstallationId(repoOwner, repoName);
            String token = gitHubAuthService.getInstallationToken(installationId);

            String url = "https://api.github.com/repos/" + repoOwner + "/" + repoName + "/issues/" + issueNumber + "/comments";

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + token);
            headers.set("Accept", "application/vnd.github+json");

            Map<String, String> body = Map.of("body", comment);
            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);

            restTemplate.exchange(url, HttpMethod.POST, request, String.class);
            System.out.println("Comment added to issue #" + issueNumber + " in " + repoOwner + "/" + repoName);
        } catch (Exception e) {
            System.err.println("Failed to add comment to issue #" + issueNumber + ": " + e.getMessage());
        }
    }

    /**
     * Fetches the installation ID for a given repository.
     * Required since we need an installation token but only have the repo name/owner in background tasks.
     */
    private long getInstallationId(String repoOwner, String repoName) throws Exception {
        String jwt = gitHubAuthService.generateJWT();
        String url = "https://api.github.com/repos/" + repoOwner + "/" + repoName + "/installation";

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + jwt);
        headers.set("Accept", "application/vnd.github+json");

        HttpEntity<Void> request = new HttpEntity<>(headers);

        @SuppressWarnings("unchecked")
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                request,
                (Class<Map<String, Object>>) (Class<?>) Map.class
        );

        Map<String, Object> body = response.getBody();
        if (body != null && body.containsKey("id")) {
            return ((Number) body.get("id")).longValue();
        }
        throw new RuntimeException("Could not find installation ID for " + repoOwner + "/" + repoName);
    }
}
