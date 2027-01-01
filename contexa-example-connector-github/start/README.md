# Write the connector yourself

[한국어](README.ko.md)

A project of its own with the parts that know GitHub already written. Fill in three classes until the five tests pass.
The result is the [finished connector](..).

```bash
cd contexa-example-connector-github/start
../../gradlew test
```

At the start four of the five tests fail.

| Order | Class | What to write | The tests that then pass |
| --- | --- | --- | --- |
| 1 | `TicketMapper.tickets` | An approved issue becomes a ticket of each assignee | |
| 2 | `TicketSync.sync` | Put the tickets into `CompanyRecordStore`, delete the ones that are gone | The four about tickets |
| 3 | `DecisionNotice.onDecisionApplied`, `text` | Write a `CHALLENGE` or a `BLOCK` with its reason to an issue | The one about the comment |

`GitHubIssues` reads GitHub, `GitHubConnectorProperties` holds the settings, and `GitHubConnectorAutoConfiguration` turns
the connector on when a repository is set. For another system, replace `GitHubIssues` and `TicketMapper`.

## Try it with the document example

From the folder of `contexa-examples`:

```bash
./gradlew --include-build contexa-example-connector-github/start -Pconnector=com.example:my-connector \
  :contexa-example-documents:bootRun --args="--contexa.connector.github.repository=your-name/your-tickets --contexa.connector.github.accounts.[your-login]=engineer --contexa.connector.github.accounts.[login-of-the-lead]=lead"
```

The issues, the token and the two GitHub accounts it takes (the employee and the lead who approves) are described in the
[README of the finished connector](../README.md#try-it-with-the-document-example).

## Publish it as your own

1. Copy this folder to a new repository. Change `group` and `version` in `build.gradle`, the name in `settings.gradle` and
   the package.
2. Write in its README which system it connects, which records it hands over and which permissions its token needs.
3. Publish it, for example to Maven Central, and add the tests to its checks.
