package io.contexa.example.connector.github;

import io.contexa.contexacore.autonomous.company.CompanyRecordStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

/** Adds the connector to an application that names a repository. */
@AutoConfiguration
@ConditionalOnProperty("contexa.connector.github.repository")
@EnableConfigurationProperties(GitHubConnectorProperties.class)
class GitHubConnectorAutoConfiguration {

    @Bean
    GitHubIssues gitHubIssues(GitHubConnectorProperties properties) {
        return new GitHubIssues(RestClient.builder(), properties);
    }

    @Bean
    TicketSync gitHubTicketSync(GitHubIssues issues, CompanyRecordStore store, GitHubConnectorProperties properties) {
        return new TicketSync(issues, new TicketMapper(properties), store, properties);
    }

    @Bean
    @ConditionalOnProperty("contexa.connector.github.notice-issue")
    DecisionNotice gitHubDecisionNotice(GitHubIssues issues, GitHubConnectorProperties properties) {
        return new DecisionNotice(issues, properties);
    }
}
