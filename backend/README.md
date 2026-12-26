# 백엔드

`backend`는 Java 21과 Gradle Wrapper 8.14.9를 사용하는 단일 Gradle 프로젝트입니다. 의존성은 [초기 기술 스택 ADR](../docs/adr/ADR-003-initial-technology-stack.md)을 따릅니다.

- [애플리케이션 진입점](./src/main/java/com/example/coursecertificates/CertificateApplication.java)은 `com.example.coursecertificates`에 있습니다.
- [기동 검증](./src/test/java/com/example/coursecertificates/bootstrap/ApplicationStartupTest.java)은 `bootstrap` 테스트 패키지에 있습니다.
- 기능 구현은 `contract`, `training`, `issuance` 책임에 맞춰 추가합니다. [시스템 구성](../docs/architecture/system-overview.md)

프로젝트 루트에서 아래 명령으로 빌드와 기동 시험을 실행합니다. Java 21과 Docker가 필요합니다.

```powershell
.\backend\gradlew.bat -p backend '-Dorg.gradle.jvmargs=-Dfile.encoding=COMPAT' build
```

Windows의 한글 경로에서는 위 옵션으로 Gradle의 테스트 실행기 인자 파일을 Windows 기본 인코딩으로 작성합니다. Java 소스는 빌드에서 UTF-8로 읽습니다. [Gradle 테스트 실행기 경로 인코딩 이슈](https://github.com/gradle/gradle/issues/30304)

[로컬 애플리케이션 실행](../infrastructure/README.md) · [테스트 범위](../tests/README.md)

## 접수와 발급 처리 설계

기관과 요청 ID를 묶어 같은 요청이 다시 들어왔는지 확인합니다. 한도는 계약별로 관리합니다.

1. 기관과 계약 월로 유효 계약을 찾습니다. 실제 예약 트랜잭션 안에서 계약 유효성과 잔여 수량을 확인합니다.
2. 요청 수량 전체를 예약할 수 있을 때만 발급 대기 행과 발행할 이벤트를 같은 트랜잭션에 저장합니다.
3. 커밋 후 접수 ID로 진행 상태를 조회할 수 있도록 합니다. PDF 생성은 별도 워커가 담당합니다.

[실패 시 상태 전이](../docs/)

[프로젝트 홈](../)
