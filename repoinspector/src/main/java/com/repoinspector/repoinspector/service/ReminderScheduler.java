package com.repoinspector.repoinspector.service;

import com.repoinspector.repoinspector.model.RepoIssue;
import com.repoinspector.repoinspector.repository.RepoIssueRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class ReminderScheduler {

    private final RepoIssueRepository repoIssueRepository;
    private final GitHubApiClient githubApiClient;
    
    private final java.util.Map<String, java.time.LocalDate> lastBacklogAlertSent = new java.util.concurrent.ConcurrentHashMap<>();

    public ReminderScheduler(RepoIssueRepository repoIssueRepository, GitHubApiClient githubApiClient) {
        this.repoIssueRepository = repoIssueRepository;
        this.githubApiClient = githubApiClient;
    }

    @Scheduled(cron = "0 0 9 * * *")
    @Scheduled(fixedRate = 60000) // Uncomment this for testing every 1 minute
    public void checkStaleIssues() {
        System.out.println("Running scheduled stale issues check...");
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<RepoIssue> staleIssues = repoIssueRepository.findByAssigneeIsNullAndCreatedAtBeforeAndReminderSentFalse(cutoff);

        if (staleIssues.isEmpty()) {
            System.out.println("No stale unassigned issues found.");
            return;
        }

        for (RepoIssue issue : staleIssues) {
            String comment = "⏰ Reminder: This issue has been unassigned for 7+ days. Please assign a maintainer.";
            
            // Add comment on GitHub
            githubApiClient.addComment(issue.getRepoOwner(), issue.getRepoName(), issue.getIssueNumber(), comment);
            
            // Update database so we don't send multiple reminders
            issue.setReminderSent(true);
            repoIssueRepository.save(issue);
        }
        System.out.println("Finished scheduled stale issues check.");
    }

    @Scheduled(cron = "0 0 9 * * *")
    @Scheduled(fixedRate = 60000) // Uncomment this for testing every 1 minute
    public void checkLargeBacklog() {
        System.out.println("Running scheduled large backlog check...");
        List<String> repos = repoIssueRepository.findDistinctRepoNames();
        java.time.LocalDate today = java.time.LocalDate.now();

        for (String repoName : repos) {
            long openCount = repoIssueRepository.countByRepoNameAndState(repoName, "open");
            if (openCount > 20) {
                java.time.LocalDate lastSent = lastBacklogAlertSent.get(repoName);
                if (lastSent == null || !lastSent.equals(today)) {
                    RepoIssue mostRecentOpen = repoIssueRepository.findFirstByRepoNameAndStateOrderByCreatedAtDesc(repoName, "open");
                    if (mostRecentOpen != null) {
                        String comment = "⚠️ This repository has a large backlog of open issues (" + openCount + " open). Consider triaging older issues.";
                        githubApiClient.addComment(mostRecentOpen.getRepoOwner(), mostRecentOpen.getRepoName(), mostRecentOpen.getIssueNumber(), comment);
                        lastBacklogAlertSent.put(repoName, today);
                    }
                }
            }
        }
        System.out.println("Finished scheduled large backlog check.");
    }
}
