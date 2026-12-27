package io.contexa.example.connector.github;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * @param repository    the repository whose issues are the company's tickets, as {@code owner/name}; the connector is off
 *                      without it
 * @param token         a token that may read the issues, and write them if {@code noticeIssue} is set; a public
 *                      repository can be read without one
 * @param label         the label of the issues that are tickets
 * @param approvedLabel the label with which an approver approves a ticket
 * @param kind          the kind of the tickets, as the company's rules name it
 * @param accounts      the application's account id of each GitHub login
 * @param interval      how often the issues are read
 * @param noticeIssue   the issue that receives a comment for each decision in {@code noticeActions}; none without it
 */
@ConfigurationProperties("contexa.connector.github")
public record GitHubConnectorProperties(String repository, String token,
                                        @DefaultValue("https://api.github.com") String apiUrl,
                                        @DefaultValue("contexa-ticket") String label,
                                        @DefaultValue("approved") String approvedLabel,
                                        @DefaultValue("CHANGE") String kind,
                                        @DefaultValue Map<String, String> accounts,
                                        @DefaultValue("30s") Duration interval,
                                        Integer noticeIssue,
                                        @DefaultValue({"CHALLENGE", "BLOCK"}) List<String> noticeActions) {
}
