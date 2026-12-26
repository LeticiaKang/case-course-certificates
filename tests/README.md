# 통합 테스트

## 초기 환경 기동 시험

[ApplicationStartupTest](../backend/src/test/java/com/example/coursecertificates/bootstrap/ApplicationStartupTest.java)는 Testcontainers로 PostgreSQL 18.7을 기동하고 Spring Boot의 실제 웹 서버와 DB 연결을 확인합니다. Flyway가 테스트 전용 테이블을 만든 뒤 JDBC로 조회합니다. 테스트 컨테이너는 개발용 Compose DB와 독립적으로 기동합니다.

Java 21과 Docker 엔진이 준비된 상태에서 프로젝트 루트에서 실행합니다.

```powershell
.\backend\gradlew.bat -p backend '-Dorg.gradle.jvmargs=-Dfile.encoding=COMPAT' test
```

## 발급 기능 검증 계획

다음 시나리오는 발급 기능 구현 단계에서 검증합니다. 메시지 전달 관련 검증은 작업 전달 방식이 확정된 뒤 구체화합니다.

- **동시 접수** — 별도 DB 연결 두 개로 잔여 2장에 각각 2장을 신청합니다. 첫 트랜잭션이 잠금을 보유한 동안 두 번째 요청이 대기하는지 확인하고, 커밋 후 접수 1건과 발급 대기 2행을 확인합니다.
- **커밋 전 실패** — 한도 예약 직후 예외를 발생시켜 예약, 수료증, 이벤트가 모두 롤백되는지 확인합니다.
- **커밋 후 실패** — 메시지 발행을 한 번 실패시킨 뒤 미발행 이벤트를 재전송합니다. 같은 이벤트를 두 번 처리해도 최종 사용량은 2건이어야 합니다.
- **취소와 완료의 경합** — 같은 발급 ID에 두 작업을 동시에 요청합니다. 한 상태 전이만 성공하고 예약이 한 번만 해제되어야 합니다.

[프로젝트 홈](../)
