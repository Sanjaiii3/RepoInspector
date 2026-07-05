package com.repoinspector.repoinspector.controller;

import com.repoinspector.repoinspector.model.RepoIssue;
import com.repoinspector.repoinspector.repository.RepoIssueRepository;
import com.repoinspector.repoinspector.service.HealthAnalyzerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@Controller
public class DashboardController {

    private final HealthAnalyzerService healthAnalyzerService;
    private final RepoIssueRepository repoIssueRepository;

    public DashboardController(HealthAnalyzerService healthAnalyzerService, RepoIssueRepository repoIssueRepository) {
        this.healthAnalyzerService = healthAnalyzerService;
        this.repoIssueRepository = repoIssueRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String repo, Model model) {
        if (repo == null || repo.trim().isEmpty()) {
            // Show empty state with just the form
            model.addAttribute("repoName", null);
            return "dashboard";
        }

        // Fetch health score stats
        Map<String, Object> health = healthAnalyzerService.getHealth(repo);
        
        // Fetch list of open issues
        List<RepoIssue> openIssues = repoIssueRepository.findByRepoNameAndState(repo, "open");

        // Add to model for Thymeleaf rendering
        model.addAttribute("repoName", repo);
        model.addAttribute("healthScore", health.get("healthScore"));
        model.addAttribute("openIssuesCount", health.get("openIssues"));
        model.addAttribute("staleIssuesCount", health.get("staleIssues"));
        model.addAttribute("openPullRequests", health.get("openPullRequests"));
        model.addAttribute("mergedPullRequests", health.get("mergedPullRequests"));
        model.addAttribute("activeContributors", health.get("activeContributors"));
        model.addAttribute("avgResponseTimeHours", health.get("avgResponseTimeHours"));
        model.addAttribute("avgResolutionTimeHours", health.get("avgResolutionTimeHours"));
        model.addAttribute("openIssues", openIssues);

        return "dashboard";
    }
}
