package com.repoinspector.repoinspector.repository;

import com.repoinspector.repoinspector.model.IssueComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IssueCommentRepository extends JpaRepository<IssueComment, Long> {
    List<IssueComment> findByRepoNameAndIssueNumberOrderByCreatedAtAsc(String repoName, Integer issueNumber);
}
