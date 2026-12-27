# 문서 관리 애플리케이션

[English](README.md)

자체 로그인을 사용하는 사내 문서 애플리케이션입니다. 직원 한 명이 프로젝트의 도면과 인사 문서를 모두 내려받을 수 있으므로,
아래의 모든 요청은 로그인과 권한 검사를 통과합니다. 그중 어떤 요청을 CONTEXA가 중단하는지 확인하는 예제입니다.

화면의 모든 판정과 이유는 AI 모델이 해당 요청에 대해 작성한 결과입니다. 미리 정한 결과가 없으므로 실행할 때마다 문장이 다르며,
판정이 달라질 수도 있습니다.

## 실행

PostgreSQL과 CONTEXA 전용 모델이 필요합니다. 준비 방법은 [예제 저장소의 안내](../README.md#what-you-need)를 확인하세요.

```bash
./gradlew :contexa-example-documents:bootRun
```

<http://localhost:8084> 에 접속합니다. 아래의 판정은 전용 모델
[contexa/contexa-community-4b](https://huggingface.co/contexa/contexa-community-4b)로 이 예제를 실행한 결과입니다.
RTX A2000(12GB)에서 측정한 판정 시간의 중앙값은 `ALLOW` 2.3초, `CHALLENGE` 3.7초, 2차 분석을 거치는 `BLOCK` 6.3초입니다(판정 302건).

판정이 더 오래 걸리는 PC에서는 `EXAMPLE_ARCHIVE_SPEED=1MB` 로 전송 시간을 늘리면 전송 중 차단을 확인할 수 있습니다.

| 계정 | 비밀번호 | 역할 |
|---|---|---|
| `engineer` | `1111` | HX-310 프로젝트 담당 |
| `lead` | `1111` | 문서 사용 결재 |
| `admin` | `1111` | 문서 접근 권한이 없는 계정 |

관리 콘솔(`/contexa/admin`)의 계정은 별도이며 `admin` / `1111` 입니다.
인증 코드는 로그에 기록됩니다. 직원의 코드는 `[StepUp][OTT]`, 관리 콘솔의 코드는 `[OTT] Sign-in code` 입니다.

## 1. 업무는 계속하고 유출은 중단

`engineer` 로 로그인하고 **문서** 화면에서 진행합니다.

1. 담당 프로젝트의 도면 31번을 내려받습니다. 파일이 전달되고 판정은 `ALLOW` 입니다.
2. 인사 문서를 ZIP으로 내려받습니다. 전송 중에 `BLOCK` 으로 판정되어 전송이 중단되고, 다음 요청은 403입니다.

57번과 같은 인사 문서 한 건은 크기가 작아 판정 전에 전달됩니다. 이 경우 `BLOCK` 은 다음 요청부터 적용됩니다.

## 2. 관리자가 차단을 해제

1. 차단 안내 화면에서 본인 확인을 완료하고 사유와 함께 해제를 요청합니다. 인증 코드는 이전 발송 30초 뒤부터 다시 발송됩니다.
2. `/contexa/admin` 에 `admin` 으로 로그인하고 **보안 > 차단된 사용자** 를 엽니다. 해제 요청, AI가 작성한 이유, 이유에 사용한 기록을 확인합니다.
3. `PENDING_ANALYSIS` 로 해제하고 사유를 입력합니다. 다음 요청을 새로 판정합니다.
4. `engineer` 로 31번을 다시 내려받습니다. `ALLOW` 로 업무를 재개합니다.

차단된 동안에는 예제의 초기화 기능을 사용할 수 없습니다. 해제는 관리 콘솔에서만 가능하며 처리자와 사유가 기록됩니다.

## 3. 판정 시점

**판정 시점** 화면은 같은 인사 문서 요청을 세 가지 방식으로 실행합니다. **통제 방식 비교** 화면은 업무 11건과 인사 문서 3건을
각각 초기화한 상태에서 요청하며, 통제 없음, 임계값 규칙, CONTEXA로 실행합니다.

| 선언 | 메서드 실행 | 판정 적용 |
|---|---|---|
| `@Protectable` | 바로 실행 | 다음 요청부터 적용. `BLOCK` 이면 전송 중인 응답도 중단 |
| `@Protectable(sync = true)` | 판정 후 실행 | 해당 요청부터 적용 |

- `ALLOW` 판정은 같은 세션의 조회에 15분 동안 다시 사용됩니다. 인사 문서는 `exportSensitive = true` 로 선언한 메서드로 조회하므로 매번 판정합니다.
- 한 세션에서는 요청을 한 건씩 분석합니다. 분석 중에 보낸 다른 요청에는 진행 중인 판정이 적용됩니다.
- CONTEXA의 기본 설정은 반출 요청을 `sync` 선언과 관계없이 실행 전에 판정합니다. 이 예제는 전송이 중단되는 과정을 확인하기 위해
  이 설정을 껐습니다(`escalate-high-risk-async-to-sync: false`). **실제 업무 시스템에서는 기본 설정을 유지하세요.**

## 4. 판정에 사용하는 업무 기록

1. `engineer` 로 담당이 아닌 HX-200 프로젝트의 도면 21번을 내려받습니다. 요청이 중단되고, 이유에 결재가 없다는 내용이 표시됩니다.
2. 2절과 같이 관리 콘솔에서 차단을 해제합니다.
3. `engineer` 로 **업무 기록** 화면에서 **결재 요청** 을 선택하고, `lead` 로 로그인하여 같은 화면에서 승인합니다.
4. `engineer` 로 21번을 다시 내려받습니다. 승인된 결재가 판정에 사용하는 기록에 포함됩니다.

**현재 공개된 전용 모델은 유효한 결재가 있어도 이 요청을 중단하는 경우가 많습니다.** 담당 프로젝트의 업무에는 해당하지 않습니다.
결재에 따라 처리하는 업무가 있으면 적용 모드로 전환하기 전에 관찰 모드(`SHADOW`)로 판정을 확인하세요.

이 화면의 담당, 결재, 회사 규정은 애플리케이션이 CONTEXA에 전달하는 기록입니다
([`CompanyRecords`](src/main/java/io/contexa/contexaexampledocuments/record/CompanyRecords.java)).
GitHub 이슈를 티켓으로 연동하는 방법은 [연동 모듈](../contexa-example-connector-github/README.md)에서 확인하세요.

## 5. 위임 범위를 벗어난 AI 에이전트

1. `engineer` 로 **AI 에이전트** 화면에서 업무를 위임합니다. 대상은 HX-310, 한도는 요청당 도면 40건입니다.
2. 40건을 요청합니다. 40건이 전달됩니다.
3. 400건을 요청합니다. 도면을 전달하기 전에 요청이 중단되고 직원 확인이 필요합니다.
4. 직원 확인 화면에서 요청을 거절합니다.
5. 40건을 요청합니다. 추가 인증 판정이 유지되는 동안에는 이 요청도 직원 확인이 필요합니다. 승인한 뒤 40건을 다시 요청하면 전달됩니다.

직원 확인 화면에서 **이상 신고 후 에이전트 정지** 를 선택하면 위임이 종료되고 에이전트가 정지됩니다. 직원의 업무는 계속됩니다.
관리자는 **보안 > 차단된 사용자 > 에이전트** 에서 해제합니다. 해제한 뒤에도 판정 시각부터 1시간 동안은 조회만 허용되며 반출은 거부됩니다.

## 관찰 모드로 먼저 확인

```bash
./gradlew :contexa-example-documents:bootRun --args="--contexa.security.zerotrust.mode=SHADOW"
```

모든 요청을 처리하고 판정만 기록합니다. 관리 콘솔의 **제로 트러스트** 화면에서 적용 모드였다면 중단했을 요청 수를 1분 이내에 확인할 수 있고,
**적용 전환** 화면에서 기록을 권장 기준과 비교할 수 있습니다. 적용 모드는 **시스템 설정** 에서 변경하며 재기동 없이 적용됩니다.

## 소스 코드 위치

| | |
|---|---|
| CONTEXA 활성화 | [`DocumentsApplication`](src/main/java/io/contexa/contexaexampledocuments/DocumentsApplication.java) |
| 보호 메서드 | [`ProtectedDocuments`](src/main/java/io/contexa/contexaexampledocuments/document/ProtectedDocuments.java), [`ProtectedDrawingHistory`](src/main/java/io/contexa/contexaexampledocuments/agent/ProtectedDrawingHistory.java) |
| 요청 내용 전달 | [`RequestFacts`](src/main/java/io/contexa/contexaexampledocuments/document/RequestFacts.java) |
| 업무 기록과 회사 규정 | [`CompanyRecords`](src/main/java/io/contexa/contexaexampledocuments/record/CompanyRecords.java), [`CompanyRule`](src/main/java/io/contexa/contexaexampledocuments/record/CompanyRule.java) |
| 로그인한 직원 전달 | [`AccountSubjectMapper`](src/main/java/io/contexa/contexaexampledocuments/account/AccountSubjectMapper.java) |
