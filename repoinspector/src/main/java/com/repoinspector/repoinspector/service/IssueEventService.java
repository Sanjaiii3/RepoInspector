package com.repoinspector.repoinspector.service;

import com.repoinspector.repoinspector.model.RepoIssue;
import com.repoinspector.repoinspector.model.PullRequest;
import com.repoinspector.repoinspector.model.Contributor;
import com.repoinspector.repoinspector.model.IssueComment;
import com.repoinspector.repoinspector.repository.RepoIssueRepository;
import com.repoinspector.repoinspector.repository.PullRequestRepository;
import com.repoinspector.repoinspector.repository.ContributorRepository;
import com.repoinspector.repoinspector.repository.IssueCommentRepository;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Processes incoming GitHub "issues" webhook events and persists them
 * to the database via {@link RepoIssueRepository}.
 *
 * <p>When the action is "opened", the service also determines and applies
 * a label to the issue on GitHub via {@link AutoLabelerService}.
 */
@Service
public class IssueEventService {

    private final RepoIssueRepository repoIssueRepository;
    private final AutoLabelerService  autoLabelerService;
    private final PullRequestRepository pullRequestRepository;
    private final ContributorRepository contributorRepository;
    private final IssueCommentRepository issueCommentRepository;

    public IssueEventService(RepoIssueRepository repoIssueRepository,
                             AutoLabelerService autoLabelerService,
                             PullRequestRepository pullRequestRepository,
                             ContributorRepository contributorRepository,
                             IssueCommentRepository issueCommentRepository) {
        this.repoIssueRepository = repoIssueRepository;
        this.autoLabelerService  = autoLabelerService;
        this.pullRequestRepository = pullRequestRepository;
        this.contributorRepository = contributorRepository;
        this.issueCommentRepository = issueCommentRepository;
    }

    /**
     * Parses a GitHub issue webhook payload, saves the issue to the database,
     * and — for "opened" events — automatically applies a label on GitHub.
     *
     * @param payloadJson raw JSON string from the GitHub webhook request body
     */
    public void handleIssueEvent(String payloadJson) {
        JSONObject payload = new JSONObject(payloadJson);

        // ── Top-level fields ──────────────────────────────────────────────────
        String action = payload.optString("action", "unknown");

        // Installation ID (present for GitHub App webhook deliveries)
        long installationId = 0L;
        JSONObject installationObj = payload.optJSONObject("installation");
        if (installationObj != null) {
            installationId = installationObj.optLong("id", 0L);
        }

        // ── Issue object ─────────────────────────────────────────────────────
        JSONObject issue = payload.getJSONObject("issue");
        String githubIssueId = String.valueOf(issue.getLong("id"));
        int    issueNumber   = issue.getInt("number");
        String title         = issue.optString("title", "");
        String body          = issue.optString("body", "");
        String state         = issue.optString("state", "open");

        // Assignee may be null — guard with optJSONObject
        String assignee = null;
        JSONObject assigneeObj = issue.optJSONObject("assignee");
        if (assigneeObj != null) {
            assignee = assigneeObj.optString("login", null);
        }

        // ── Repository object ─────────────────────────────────────────────────
        JSONObject repository = payload.getJSONObject("repository");
        String repoName  = repository.optString("name", "");
        String repoOwner = repository.getJSONObject("owner").optString("login", "");

        // ── Build and save RepoIssue ──────────────────────────────────────────
        RepoIssue repoIssue = new RepoIssue();
        repoIssue.setGithubIssueId(githubIssueId);
        repoIssue.setIssueNumber(issueNumber);
        repoIssue.setTitle(title);
        repoIssue.setBody(body);
        repoIssue.setState(state);
        repoIssue.setAssignee(assignee);
        repoIssue.setRepoName(repoName);
        repoIssue.setRepoOwner(repoOwner);
        String createdAtStr = issue.optString("created_at");
        LocalDateTime createdAt = (createdAtStr != null && !createdAtStr.isEmpty()) 
                ? java.time.ZonedDateTime.parse(createdAtStr).toLocalDateTime() 
                : LocalDateTime.now();
        repoIssue.setCreatedAt(createdAt);

        if ("closed".equals(action)) {
            String closedAtStr = issue.optString("closed_at");
            if (closedAtStr != null && !closedAtStr.isEmpty()) {
                repoIssue.setClosedAt(java.time.ZonedDateTime.parse(closedAtStr).toLocalDateTime());
            } else {
                repoIssue.setClosedAt(LocalDateTime.now());
            }
        }

        repoIssueRepository.save(repoIssue);

        System.out.println("Saved issue #" + issueNumber + " to database"
                + " (action=" + action + ", repo=" + repoOwner + "/" + repoName + ")");

        // ── Auto-labeling — only for newly opened issues ──────────────────────
        if ("opened".equals(action)) {
            String label = autoLabelerService.determineLabel(title, body);

            // Persist the chosen label on the entity
            repoIssue.setCurrentLabel(label);
            repoIssueRepository.save(repoIssue);

            // Apply the label on GitHub (no-op / logs error if installationId is 0)
            if (installationId > 0) {
                autoLabelerService.applyLabel(
                        installationId, repoOwner, repoName, issueNumber, label);
            } else {
                System.out.println("No installation ID in payload — skipping GitHub label API call. "
                        + "Label determined: '" + label + "'");
            }
        }
    }

    public void handlePullRequestEvent(String payloadJson) {
        JSONObject payload = new JSONObject(payloadJson);
        String action = payload.optString("action", "unknown");

        JSONObject pr = payload.getJSONObject("pull_request");
        String githubPrId = String.valueOf(pr.getLong("id"));
        int prNumber = pr.getInt("number");
        String title = pr.optString("title", "");
        String state = pr.optString("state", "open");
        boolean merged = pr.optBoolean("merged", false);

        if ("closed".equals(state) && merged) {
            state = "merged";
        }

        String authorLogin = pr.getJSONObject("user").optString("login", "");

        JSONObject repository = payload.getJSONObject("repository");
        String repoName = repository.optString("name", "");
        String repoOwner = repository.getJSONObject("owner").optString("login", "");

        PullRequest pullRequest = new PullRequest();
        pullRequest.setGithubPrId(githubPrId);
        pullRequest.setPrNumber(prNumber);
        pullRequest.setRepoOwner(repoOwner);
        pullRequest.setRepoName(repoName);
        pullRequest.setTitle(title);
        pullRequest.setState(state);
        pullRequest.setAuthorLogin(authorLogin);

        String createdAtStr = pr.optString("created_at");
        if (createdAtStr != null && !createdAtStr.isEmpty()) {
            pullRequest.setCreatedAt(java.time.ZonedDateTime.parse(createdAtStr).toLocalDateTime());
        } else {
            pullRequest.setCreatedAt(LocalDateTime.now());
        }

        if ("closed".equals(action)) {
            String closedAtStr = pr.optString("closed_at");
            if (closedAtStr != null && !closedAtStr.isEmpty()) {
                pullRequest.setClosedAt(java.time.ZonedDateTime.parse(closedAtStr).toLocalDateTime());
            } else {
                pullRequest.setClosedAt(LocalDateTime.now());
            }

            if (merged) {
                String mergedAtStr = pr.optString("merged_at");
                if (mergedAtStr != null && !mergedAtStr.isEmpty()) {
                    pullRequest.setMergedAt(java.time.ZonedDateTime.parse(mergedAtStr).toLocalDateTime());
                } else {
                    pullRequest.setMergedAt(LocalDateTime.now());
                }
            }
        }

        pullRequestRepository.save(pullRequest);
        System.out.println("Saved pull request #" + prNumber + " to database (action=" + action + ")");
    }

    public void handleIssueCommentEvent(String payloadJson) {
        JSONObject payload = new JSONObject(payloadJson);
        String action = payload.optString("action", "unknown");

        if (!"created".equals(action)) {
            return;
        }

        JSONObject comment = payload.getJSONObject("comment");
        String githubCommentId = String.valueOf(comment.getLong("id"));
        String authorLogin = comment.getJSONObject("user").optString("login", "");
        String createdAtStr = comment.optString("created_at");

        JSONObject issue = payload.getJSONObject("issue");
        int issueNumber = issue.getInt("number");

        JSONObject repository = payload.getJSONObject("repository");
        String repoName = repository.optString("name", "");
        String repoOwner = repository.getJSONObject("owner").optString("login", "");

        IssueComment issueComment = new IssueComment();
        issueComment.setGithubCommentId(githubCommentId);
        issueComment.setIssueNumber(issueNumber);
        issueComment.setRepoOwner(repoOwner);
        issueComment.setRepoName(repoName);
        issueComment.setAuthorLogin(authorLogin);

        if (createdAtStr != null && !createdAtStr.isEmpty()) {
            issueComment.setCreatedAt(java.time.ZonedDateTime.parse(createdAtStr).toLocalDateTime());
        } else {
            issueComment.setCreatedAt(LocalDateTime.now());
        }

        issueCommentRepository.save(issueComment);
        System.out.println("Saved issue comment for issue #" + issueNumber + " to database");

        Contributor contributor = contributorRepository.findByRepoNameAndLogin(repoName, authorLogin);
        if (contributor == null) {
            contributor = new Contributor();
            contributor.setLogin(authorLogin);
            contributor.setRepoOwner(repoOwner);
            contributor.setRepoName(repoName);
        }
        contributor.setLastActiveAt(LocalDateTime.now());
        contributorRepository.save(contributor);
    }
}
