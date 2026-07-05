package com.repoinspector.repoinspector.controller;

import com.repoinspector.repoinspector.service.IssueEventService;
import org.springframework.web.bind.annotation.*;

/**
 * Receives incoming GitHub webhook POST requests at {@code /webhook}.
 * Routes each event to the appropriate service based on the
 * {@code X-GitHub-Event} header value.
 */
@RestController
public class WebhookController {

    private final IssueEventService issueEventService;

    public WebhookController(IssueEventService issueEventService) {
        this.issueEventService = issueEventService;
    }

    /**
     * Entry point for all GitHub webhook deliveries.
     *
     * @param eventType the value of the {@code X-GitHub-Event} header
     *                  (e.g. "issues", "push", "pull_request")
     * @param payload   raw JSON request body sent by GitHub
     * @return acknowledgement string (HTTP 200)
     */
    @PostMapping("/webhook")
    public String receiveWebhook(
            @RequestHeader(value = "X-GitHub-Event", defaultValue = "") String eventType,
            @RequestBody String payload) {

        System.out.println("Received webhook: X-GitHub-Event=" + eventType);

        if ("issues".equals(eventType)) {
            issueEventService.handleIssueEvent(payload);
        } else if ("pull_request".equals(eventType)) {
            issueEventService.handlePullRequestEvent(payload);
        } else if ("issue_comment".equals(eventType)) {
            issueEventService.handleIssueCommentEvent(payload);
        } else {
            System.out.println("Unhandled event type: " + eventType);
            System.out.println(payload);
        }

        return "Webhook received successfully";
    }
}
