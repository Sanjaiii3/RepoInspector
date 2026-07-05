package com.repoinspector.repoinspector.service;

import com.repoinspector.repoinspector.model.RepoIssue;
import com.repoinspector.repoinspector.model.IssueComment;
import com.repoinspector.repoinspector.repository.RepoIssueRepository;
import com.repoinspector.repoinspector.repository.PullRequestRepository;
import com.repoinspector.repoinspector.repository.ContributorRepository;
import com.repoinspector.repoinspector.repository.IssueCommentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HealthAnalyzerService {

    private final RepoIssueRepository repoIssueRepository;
    private final PullRequestRepository pullRequestRepository;
    private final ContributorRepository contributorRepository;
    private final IssueCommentRepository issueCommentRepository;

    public HealthAnalyzerService(RepoIssueRepository repoIssueRepository,
                                 PullRequestRepository pullRequestRepository,
                                 ContributorRepository contributorRepository,
                                 IssueCommentRepository issueCommentRepository) {
        this.repoIssueRepository = repoIssueRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.contributorRepository = contributorRepository;
        this.issueCommentRepository = issueCommentRepository;
    }

    public Map<String, Object> getHealth(String repoName) {
        long totalIssues = repoIssueRepository.countByRepoName(repoName);
        if (totalIssues == 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("repoName", repoName);
            result.put("healthScore", 100L);
            result.put("openIssues", 0L);
            result.put("staleIssues", 0L);
            return result;
        }

        long openIssues = repoIssueRepository.countByRepoNameAndState(repoName, "open");

        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<RepoIssue> staleIssuesList = repoIssueRepository.findByRepoNameAndAssigneeIsNullAndCreatedAtBefore(repoName, cutoff);
        long staleIssues = staleIssuesList.size();

        long openPullRequests = pullRequestRepository.countByRepoNameAndState(repoName, "open");
        long mergedPullRequests = pullRequestRepository.countByRepoNameAndState(repoName, "merged");
        long activeContributors = contributorRepository.countByRepoNameAndLastActiveAtAfter(repoName, LocalDateTime.now().minusDays(30));

        List<RepoIssue> allIssues = repoIssueRepository.findByRepoName(repoName);
        long totalResponseTimeHours = 0;
        int respondedIssuesCount = 0;
        long totalResolutionTimeHours = 0;
        int resolvedIssuesCount = 0;

        for (RepoIssue issue : allIssues) {
            List<IssueComment> comments = issueCommentRepository.findByRepoNameAndIssueNumberOrderByCreatedAtAsc(repoName, issue.getIssueNumber());
            if (!comments.isEmpty()) {
                IssueComment firstComment = comments.get(0);
                long hours = Duration.between(issue.getCreatedAt(), firstComment.getCreatedAt()).toHours();
                if (hours >= 0) {
                    totalResponseTimeHours += hours;
                    respondedIssuesCount++;
                }
            }

            if (issue.getClosedAt() != null) {
                long hours = Duration.between(issue.getCreatedAt(), issue.getClosedAt()).toHours();
                if (hours >= 0) {
                    totalResolutionTimeHours += hours;
                    resolvedIssuesCount++;
                }
            }
        }

        long avgResponseTimeHours = respondedIssuesCount > 0 ? totalResponseTimeHours / respondedIssuesCount : 0;
        long avgResolutionTimeHours = resolvedIssuesCount > 0 ? totalResolutionTimeHours / resolvedIssuesCount : 0;

        long healthScore = 100;

        long openDeduction = openIssues * 2;
        if (openDeduction > 25) {
            openDeduction = 25;
        }

        long staleDeduction = staleIssues * 5;
        if (staleDeduction > 20) {
            staleDeduction = 20;
        }

        long responseTimeDeduction = avgResponseTimeHours;
        if (responseTimeDeduction > 15) {
            responseTimeDeduction = 15;
        }

        long resolutionTimeDeduction = avgResolutionTimeHours / 24; // 1 point per day
        if (resolutionTimeDeduction > 15) {
            resolutionTimeDeduction = 15;
        }

        healthScore -= (openDeduction + staleDeduction + responseTimeDeduction + resolutionTimeDeduction);
        if (healthScore < 0) {
            healthScore = 0;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("repoName", repoName);
        result.put("healthScore", healthScore);
        result.put("openIssues", openIssues);
        result.put("staleIssues", staleIssues);
        result.put("openPullRequests", openPullRequests);
        result.put("mergedPullRequests", mergedPullRequests);
        result.put("activeContributors", activeContributors);
        result.put("avgResponseTimeHours", avgResponseTimeHours);
        result.put("avgResolutionTimeHours", avgResolutionTimeHours);

        return result;
    }
}
