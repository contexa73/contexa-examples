# 연동 모듈 직접 작성

[English](README.md)

GitHub을 호출하는 부분이 작성되어 있는 독립 프로젝트입니다. 시험 5건이 모두 통과할 때까지 클래스 세 개를 완성합니다.
결과는 [완성된 연동 모듈](..)과 같습니다.

```bash
cd contexa-example-connector-github/start
../../gradlew test
```

시작 상태에서는 5건 중 4건이 실패합니다.

| 순서 | 클래스 | 작성할 내용 | 통과하는 시험 |
| --- | --- | --- | --- |
| 1 | `TicketMapper.tickets` | 승인된 이슈를 담당자별 티켓으로 변환 | |
| 2 | `TicketSync.sync` | 티켓을 `CompanyRecordStore` 에 저장하고, 없어진 티켓을 삭제 | 티켓에 관한 4건 |
| 3 | `DecisionNotice.onDecisionApplied`, `text` | `CHALLENGE` 와 `BLOCK` 판정을 이유와 함께 이슈에 기록 | 댓글에 관한 1건 |

`GitHubIssues` 는 GitHub을 조회하고, `GitHubConnectorProperties` 는 설정을 보관하며, `GitHubConnectorAutoConfiguration` 은
저장소를 설정하면 연동을 시작합니다. 다른 시스템을 연동할 때는 `GitHubIssues` 와 `TicketMapper` 를 교체합니다.

## 문서 관리 예제에서 확인

`contexa-examples` 폴더에서 실행합니다.

```bash
./gradlew --include-build contexa-example-connector-github/start -Pconnector=com.example:my-connector \
  :contexa-example-documents:bootRun --args="--contexa.connector.github.repository=your-name/your-tickets --contexa.connector.github.accounts.[your-login]=engineer --contexa.connector.github.accounts.[login-of-the-lead]=lead"
```

GitHub 계정이 두 개 필요합니다. 하나는 티켓을 요청하는 직원, 다른 하나는 승인하는 책임자의 계정입니다.
직원 본인이 승인한 티켓은 승인으로 인정되지 않습니다.
이슈와 토큰의 준비 방법은 [완성된 연동 모듈의 안내](../README.md#try-it-with-the-document-example)에 있습니다.

## 본인 이름으로 공개

1. 이 폴더를 새 저장소로 복사합니다. `build.gradle` 의 `group` 과 `version`, `settings.gradle` 의 이름, 패키지를 변경합니다.
2. README에 연동하는 시스템, 전달하는 기록, 토큰에 필요한 권한을 작성합니다.
3. Maven Central 등에 배포하고, 저장소의 자동 검사에 시험을 추가합니다.
