package com.repoinspector.repoinspector.repository;

import com.repoinspector.repoinspector.model.RepoIssue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RepoIssueRepository extends JpaRepository<RepoIssue, Long> {

    /**
     * Finds all issues for a given repository filtered by state.
     */
    List<RepoIssue> findByRepoNameAndState(String repoName, String state);

    /**
     * Counts issues for a given repository filtered by state.
     */
    long countByRepoNameAndState(String repoName, String state);

    /**
     * Counts all issues for a given repository.
     */
    long countByRepoName(String repoName);

    /**
     * Finds issues with no assignee, created before the given date/time,
     * and where a reminder has not yet been sent.
     */
    List<RepoIssue> findByAssigneeIsNullAndCreatedAtBeforeAndReminderSentFalse(LocalDateTime before);

    /**
     * Finds issues for a given repository with no assignee, created before the given date/time.
     */
    List<RepoIssue> findByRepoNameAndAssigneeIsNullAndCreatedAtBefore(String repoName, LocalDateTime cutoff);

    /**
     * Finds the most recently created issue for a given repo and state.
     */
    RepoIssue findFirstByRepoNameAndStateOrderByCreatedAtDesc(String repoName, String state);

    /**
     * Finds all issues for a given repository.
     */
    List<RepoIssue> findByRepoName(String repoName);

    /**
     * Finds all distinct repository names.
     */
    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT r.repoName FROM RepoIssue r")
    List<String> findDistinctRepoNames();
}
