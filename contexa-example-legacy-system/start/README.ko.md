# CONTEXA 적용 전의 기존 시스템

[English](README.md)

자체 로그인을 사용하며 CONTEXA가 적용되지 않은 애플리케이션입니다. 아래 7단계로 CONTEXA를 추가하면
[완성 예제](..)와 같아집니다. 로그인, 역할 검사, 데이터베이스는 변경하지 않습니다.

```bash
cd contexa-example-legacy-system/start
../../gradlew bootRun
```

<http://localhost:9090/legacy/login> 에서 `kim_manager` / `manager123` 으로 로그인하고 고객 목록을 조회합니다.

## 1. 의존성 추가: `build.gradle`

```groovy
implementation 'ai.ctxa:spring-boot-starter-contexa:0.5.0'
implementation 'org.springframework.boot:spring-boot-starter-security'
implementation platform('org.springframework.ai:spring-ai-bom:2.1.0')
implementation 'org.springframework.ai:spring-ai-starter-model-openai'
implementation 'org.springframework.ai:spring-ai-starter-model-ollama'
implementation 'org.springframework.ai:spring-ai-starter-vector-store-pgvector'
runtimeOnly 'org.postgresql:postgresql'
```

## 2. CONTEXA 활성화: `ContexaExampleLegacySystemApplication`

`SANDBOX` 는 애플리케이션의 기존 로그인을 유지합니다.

```java
@EnableAISecurity(mode = SecurityMode.SANDBOX)
@SpringBootApplication
```

## 3. 로그인한 사용자 연결: 새 클래스 `LegacySubjectResolver`

[완성 예제](../src/main/java/io/contexa/contexaexamplelegacysystem/legacy/filter/LegacySubjectResolver.java)에서 복사합니다.
기존 로그인이 세션에 저장한 사용자를 CONTEXA에 전달합니다.

## 4. 로그인과 로그아웃 전달: `LegacyAuthFilter`

```java
// createSession: 세션에 사용자를 저장한 다음
ContexaBridge.signedIn(request, LegacySubjectResolver.subjectOf(userSession));
// handleLogout: 세션에서 사용자를 제거하기 전
ContexaBridge.signedOut(request, userSession.getUserId());
```

## 5. 판정 대상 선언: `CustomerController`

```java
@Protectable                // 목록: 응답과 동시에 판정
@Protectable(sync = true)   // 내보내기: 실행 전에 판정
```

## 6. 설정 추가: `application.yml`

[완성 예제](../src/main/resources/application.yml)에서 `spring.ai` 와 `contexa` 구간 전체를 복사합니다.
운영 모드는 `SHADOW` 입니다. 모든 요청을 처리하고 판정만 기록합니다.

## 7. 판정 안내 화면 연결: `legacy-dashboard.html`

마지막 `<script>` 앞에 추가합니다.

```html
<script src="/js/contexa-mfa-sdk.js"></script>
```

PostgreSQL과 Contexa 모델을 준비하고([준비 사항](../../README.md#what-you-need)) 다시 실행합니다. 요청마다 로그에 `[Contexa][Decision]`
기록이 표시되고, 관리 콘솔(`/contexa/admin`)에서 판정 기록을 확인할 수 있습니다.
