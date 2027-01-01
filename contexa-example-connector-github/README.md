# GitHub ticket connector

A small library that connects the issues of a GitHub repository to Contexa. With it, the reason for a request that is
written in an issue ("engineer works on HX-200 until January 31, approved by the lead") is weighed by the decision.

- **Issues to tickets**: every issue with the label `contexa-ticket` becomes a ticket in Contexa's business records once
  it is approved. The issues are read every 30 seconds.
- **Decisions to an issue** (optional): a `CHALLENGE` or a `BLOCK` is written as a comment, with the reason of the model.

| In the issue | In the ticket |
| --- | --- |
| Assignee | The account the ticket is for (`accounts` maps GitHub logins to accounts) |
| Answer to `Target` | The project the ticket covers |
| Answer to `Last day` | The end of the ticket |
| The label `approved` | Status `APPROVED`; whoever added the label is the approver |
| No such label | No ticket: a request nobody approved is not a record |
| Closed issue | Status `CLOSED` |

An issue without a readable `Target` and `Last day` is not sent, and the log says which one. While GitHub does not
answer, the tickets of the last answer stay until their last day.

The tickets are kept in the Contexa database. When you stop using the connector, remove them in the console under
**Company Records** (`/contexa/admin/company-records`); otherwise they count until their last day.

> Anyone who can add labels in the repository can approve a ticket. Use a repository in which only approvers have the
> triage role or higher.

> The approver has to be someone other than the assignee. Contexa compares the two and does not accept a ticket that the
> employee approved: it is listed with the records, but it covers no request.

## Try it with the document example

You need **two GitHub accounts**: your own for the employee, and a second one for the project lead who approves.

1. Create a private repository and copy [`issue-form/contexa-ticket.yml`](issue-form/contexa-ticket.yml) to its
   `.github/ISSUE_TEMPLATE/` folder. Create the labels `contexa-ticket` and `approved`. Invite the account of the lead
   under **Settings > Collaborators** and accept the invitation with it.
2. Create a fine-grained token for that repository only, with **Issues: Read** (**Read and write** if decisions are to be
   written as comments), and put it in the environment variable `CONTEXA_CONNECTOR_GITHUB_TOKEN`.
3. Start the document example with the connector. `accounts` names both people:

   ```bash
   ./gradlew -PgithubTickets :contexa-example-documents:bootRun --args="--contexa.connector.github.repository=your-name/your-tickets --contexa.connector.github.accounts.[your-login]=engineer --contexa.connector.github.accounts.[login-of-the-lead]=lead"
   ```

4. With your own account, open an issue with the form: target `HX-200`, a last day in the future, yourself as the
   assignee. Sign in to the example as `engineer` and download document 21: nobody approved the issue, so nothing covers
   the request yet.
5. With the account of the lead, add the label `approved` to the issue. Within 30 seconds the ticket is in
   **Business records**.
6. Choose "Reset decision" and download document 21 again. If the first request blocked the account, release it in the
   console instead, as in
   [section 2 of the document example](../contexa-example-documents/README.md#2-an-administrator-releases-the-account).

## Use it in your own application

Add the module as a dependency next to the Contexa starter and set the repository. Without
`contexa.connector.github.repository` the connector does nothing.

```yaml
contexa:
  connector:
    github:
      repository: your-name/your-tickets
      token: ${GITHUB_TICKETS_TOKEN}
      kind: CHANGE            # the kind of ticket your company rules name
      accounts:
        "[octocat]": engineer # GitHub login: account of your application
        "[monalisa]": lead    # the approvers as well
      notice-issue: 1         # optional: the issue that receives the decisions
```

## Write a connector for another system

[`start`](start/README.md) is a project of its own with the tests and without the solution: write the connector there step by
step, then publish it under your name.

The connector is five short classes, and only `GitHubIssues` knows GitHub. For Jira, Slack or an approval system of your
own, replace two parts:

1. **Read** the records of the system (`GitHubIssues`).
2. **Map** them to `CompanyRecordSet.Ticket` (`TicketMapper`). Write only what the system holds: a missing last day
   stays missing. Hand over what someone approved, not what is still waiting. The decision depends on these facts.

`TicketSync` then hands them to `CompanyRecordStore.put(...)` and deletes the ones that are gone. `DecisionNotice`
receives the decisions through the interface `LlmAnalysisEventObserver`.

```bash
./gradlew :contexa-example-connector-github:test
```
