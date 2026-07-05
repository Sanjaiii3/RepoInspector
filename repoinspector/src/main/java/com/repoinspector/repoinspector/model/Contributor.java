package com.repoinspector.repoinspector.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "contributor")
public class Contributor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String login;
    private String repoOwner;
    private String repoName;
    
    private Integer issuesResolvedCount = 0;
    private Integer prsMergedCount = 0;
    
    private LocalDateTime lastActiveAt;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getRepoOwner() { return repoOwner; }
    public void setRepoOwner(String repoOwner) { this.repoOwner = repoOwner; }
    public String getRepoName() { return repoName; }
    public void setRepoName(String repoName) { this.repoName = repoName; }
    public Integer getIssuesResolvedCount() { return issuesResolvedCount; }
    public void setIssuesResolvedCount(Integer issuesResolvedCount) { this.issuesResolvedCount = issuesResolvedCount; }
    public Integer getPrsMergedCount() { return prsMergedCount; }
    public void setPrsMergedCount(Integer prsMergedCount) { this.prsMergedCount = prsMergedCount; }
    public LocalDateTime getLastActiveAt() { return lastActiveAt; }
    public void setLastActiveAt(LocalDateTime lastActiveAt) { this.lastActiveAt = lastActiveAt; }
}
