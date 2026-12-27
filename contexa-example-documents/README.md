# Document application

[한국어](README.ko.md)

An internal document application with its own sign-in. One employee may download both the drawings and the HR files of
a project, so every request below passes authentication and authorization. The example shows which of them Contexa stops.

Every decision and every reason on the screens is the answer of the AI model to that request. Nothing is scripted, so
two runs can differ in a sentence and sometimes in a decision.

## Run it

You need PostgreSQL and the Contexa model as described in the [README of the examples](../README.md#what-you-need).

```bash
./gradlew :contexa-example-documents:bootRun
```

Open <http://localhost:8084>. The results below are those of
[contexa/contexa-community-4b](https://huggingface.co/contexa/contexa-community-4b) with this example. On an RTX A2000 (12 GB)
an `ALLOW` took 2.3 seconds, a `CHALLENGE` 3.7 and a `BLOCK`, which takes a second analysis, 6.3 (median of 302 decisions).

A slower computer needs a longer transfer for a block to arrive in time: set `EXAMPLE_ARCHIVE_SPEED=1MB`.

| Account | Password | |
|---|---|---|
| `engineer` | `1111` | Works on project HX-310 |
| `lead` | `1111` | Approves the use of documents |
| `admin` | `1111` | Opens the application without access to documents |

The console at `/contexa/admin` has an account of its own, also `admin` / `1111`.

The codes for a verification are written to the log: `[StepUp][OTT]` for an employee, `[OTT] Sign-in code` for the console.

## 1. Work continues and the leak stops

Sign in as `engineer` and stay on **Documents**.

1. Download 31, a drawing of the own project. The file arrives and the decision is `ALLOW`.
2. Download the HR documents as a ZIP. The decision arrives during the transfer and is `BLOCK`: the transfer is cut off
   and the next request answers 403.

A single HR document, such as 57, is small enough to be delivered before its decision. The `BLOCK` then applies from the
next request.

## 2. An administrator releases the account

1. The page of the blocked account offers a verification and then a request for release with a reason. A new code is
   sent at the earliest 30 seconds after the previous one.
2. Sign in to `/contexa/admin` as `admin` and open **Security > Blocked Users**. The request, the reason of the model and
   the records it cited are there.
3. Release the account with `PENDING_ANALYSIS`, so that the next request is decided anew, and enter a reason.
4. Download 31 again as `engineer`. Work continues with `ALLOW`.

While the account is blocked, the example resets nothing: only the console releases it, with a record of who did it.

## 3. When the decision is made

**Decision timing** runs the same HR request three ways, and **Compare controls** runs 11 requests for work and 3 for HR
files, each group from a reset state, without a control, with a threshold rule and with Contexa.

| Declaration | The method runs | The decision applies |
|---|---|---|
| `@Protectable` | at once | from the next request, and to a response that is still being sent when it is a `BLOCK` |
| `@Protectable(sync = true)` | after the decision | to this request |

- An `ALLOW` answers the further reads of the same session for 15 minutes without a new analysis. The HR files are read
  by a method with `exportSensitive = true`, which is decided each time.
- Contexa analyses one request of a session at a time. Another one sent meanwhile follows that decision.
- By default Contexa decides an export before it runs, also without `sync`. This example turns that off
  (`escalate-high-risk-async-to-sync: false`) to show a transfer being cut off. **Keep the default for real exports.**

## 4. Business records in the decision

1. As `engineer`, download 21, a drawing of project HX-200, which is not the engineer's. The request is stopped, and the
   reason names the missing approval.
2. Release the account in the console, as in section 2.
3. As `engineer`, open **Business records** and choose **Request approval**. As `lead`, approve it in the same screen.
4. As `engineer`, download 21 again. The approval is now among the records the decision weighs.

The approval covers 20 documents. The application reports each document it hands over, so a request that goes beyond the
20 is no longer covered.

Once a ticket system is connected, a change ticket of the project lead stands for the approval: the rule for project
documents then declares the exception `TICKET` with the kind `CHANGE`. The Contexa release this example is built with
(0.4.0) still asks for the approval; the exception takes effect with the next release.

**The model published now often stops such a request although the approval is valid.** Requests for a project that is
assigned to the employee are not affected. Where work depends on approvals, observe the decisions with `SHADOW` before you
enforce them.

The assignments, approvals and company rules on this screen are what the application hands to Contexa
([`CompanyRecords`](src/main/java/io/contexa/contexaexampledocuments/record/CompanyRecords.java)). To add tickets from a
GitHub repository, see the [connector](../contexa-example-connector-github/README.md).

## 5. An AI agent within its delegation

1. As `engineer`, open **AI agent** and delegate the work: up to 40 drawings per request, for HX-310.
2. Request 40. They are delivered.
3. Request 400. The request is stopped before any drawing leaves, and the employee is asked to confirm it.
4. Open the confirmation page and reject the request.
5. Request 40. While the challenge holds, this request also waits for the employee. Approve it, request 40 again, and the
   drawings are delivered.

**Report and stop the agent** on the confirmation page ends the delegation and stops the agent, while the employee keeps
working. An administrator releases it in **Security > Blocked Users > Agents**. After the release the agent may only read for an
hour, counted from the decision; an export is refused until then.

## Watch first, enforce later

```bash
./gradlew :contexa-example-documents:bootRun --args="--contexa.security.zerotrust.mode=SHADOW"
```

Every request is served and the decisions are only recorded. **Zero Trust** in the console shows within a minute how many
requests enforcing would have stopped, and **Zero Trust > Adoption** compares the records with the recommended
criteria. Change the mode in **System Settings**; it takes effect without a restart.

## Where to look in the code

| | |
|---|---|
| Turning Contexa on | [`DocumentsApplication`](src/main/java/io/contexa/contexaexampledocuments/DocumentsApplication.java) |
| Protected methods | [`ProtectedDocuments`](src/main/java/io/contexa/contexaexampledocuments/document/ProtectedDocuments.java), [`ProtectedDrawingHistory`](src/main/java/io/contexa/contexaexampledocuments/agent/ProtectedDrawingHistory.java) |
| What a request asks for | [`RequestFacts`](src/main/java/io/contexa/contexaexampledocuments/document/RequestFacts.java) |
| Business records and rules | [`CompanyRecords`](src/main/java/io/contexa/contexaexampledocuments/record/CompanyRecords.java), [`CompanyRule`](src/main/java/io/contexa/contexaexampledocuments/record/CompanyRule.java) |
| The signed-in employee | [`AccountSubjectMapper`](src/main/java/io/contexa/contexaexampledocuments/account/AccountSubjectMapper.java) |
