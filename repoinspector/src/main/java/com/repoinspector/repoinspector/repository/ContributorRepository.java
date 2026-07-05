package com.repoinspector.repoinspector.repository;

import com.repoinspector.repoinspector.model.Contributor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ContributorRepository extends JpaRepository<Contributor, Long> {
    Contributor findByRepoNameAndLogin(String repoName, String login);
    long countByRepoNameAndLastActiveAtAfter(String repoName, LocalDateTime date);
}
