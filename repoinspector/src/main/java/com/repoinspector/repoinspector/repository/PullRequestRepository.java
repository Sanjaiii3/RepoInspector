package com.repoinspector.repoinspector.repository;

import com.repoinspector.repoinspector.model.PullRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PullRequestRepository extends JpaRepository<PullRequest, Long> {
    List<PullRequest> findByRepoName(String repoName);
    long countByRepoNameAndState(String repoName, String state);
}
