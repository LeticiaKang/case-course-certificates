# 로컬 실행

Java 21, PowerShell 7, Docker Engine과 Docker Compose를 사용합니다. 빌드와 애플리케이션 실행에는 [Gradle Wrapper](../backend/gradlew.bat)를 사용합니다. `JAVA_HOME`을 JDK 21로 지정하고 IDE에서 실행할 때는 프로젝트의 Gradle JVM도 Java 21로 선택합니다.

## PostgreSQL과 애플리케이션 기동

프로젝트 루트의 같은 PowerShell 세션에서 실행합니다. 첫 명령의 입력은 해당 세션에만 설정됩니다.

```powershell
Set-Item -Path Env:CERTIFICATE_DB_PASSWORD -Value (Read-Host -Prompt '로컬 PostgreSQL 비밀번호' -MaskInput)
docker compose -f infrastructure/compose.yaml up -d --wait
.\backend\gradlew.bat -p backend bootJar
& (Join-Path $env:JAVA_HOME 'bin/java.exe') -jar .\backend\build\libs\case-course-certificates-0.1.0-SNAPSHOT.jar --spring.profiles.active=local
```

[Compose 설정](./compose.yaml)은 PostgreSQL 18.7을 로컬 포트 `5432`에 연결합니다. [애플리케이션의 로컬 프로필](../backend/src/main/resources/application-local.yaml)도 같은 값을 사용합니다. 포트, DB 이름과 사용자 기본값은 다음 환경 변수로 바꿀 수 있습니다.

| 환경 변수 | 기본값 |
| --- | --- |
| `CERTIFICATE_DB_PORT` | `5432` |
| `CERTIFICATE_DB_NAME` | `course_certificates` |
| `CERTIFICATE_DB_USER` | `course_certificates` |
| `CERTIFICATE_DB_PASSWORD` | 기동 전 입력 |

DB 이름, 사용자, 비밀번호는 볼륨을 처음 초기화할 때 적용됩니다. 기존 볼륨으로 다시 기동할 때는 처음 설정한 값을 사용합니다.

Spring Boot 로그의 `Started CertificateApplication`으로 기동을 확인합니다. 로컬 HTTP 포트의 기본값은 `8080`이며, 변경할 때는 `SERVER_PORT`를 사용합니다. 현재 기본 경로 `/`의 응답은 `404`입니다. Flyway는 Spring Boot의 기동 과정에서 실행되며 업무 테이블 마이그레이션은 기능 구현 단계에서 추가합니다.

애플리케이션을 종료한 뒤 아래 명령으로 개발용 PostgreSQL을 내립니다. 다음 기동에서는 같은 데이터 볼륨을 사용합니다.

```powershell
docker compose -f infrastructure/compose.yaml down
```

[통합 테스트 실행](../tests/README.md) · [프로젝트 홈](../)
