# ADR-003. 초기 기술 스택과 빌드 구성

## 상태

`Accepted`

## 배경

초기 개발에는 로컬과 CI에서 재현할 수 있는 빌드와 PostgreSQL 환경이 필요합니다. 핵심 검증 대상은 기관 범위 조건, 월 계약 고유 제약, SQL 갱신 결과와 쓰기 트랜잭션입니다. [요구사항 검토](../architecture/requirements-review.md)

## 결정

| 영역 | 선택 |
| --- | --- |
| 실행과 빌드 | Java 21, Spring Boot 4.1.4, Gradle Wrapper 8.14.9, `backend` 단일 Gradle 모듈 |
| 데이터 액세스 | MyBatis Spring Boot Starter 4.1.0, PostgreSQL 18.7 |
| 마이그레이션 | Spring Boot 4.1.4 BOM의 Flyway 12.4.0, PostgreSQL용 Flyway 모듈 |
| 통합 검증 | Spring Boot 4.1.4 BOM의 Testcontainers 2.0.5와 PostgreSQL 테스트 모듈 |

개발용 PostgreSQL은 Docker Compose로 실행합니다. 통합 테스트는 개발용 DB와 분리된 PostgreSQL 컨테이너를 사용합니다. IDE의 Gradle JVM과 빌드의 Java toolchain은 프로젝트 기준으로 Java 21을 사용합니다. [기술 스택과 공식 자료](../architecture/technology-stack.md) · [Gradle Java toolchain](https://docs.gradle.org/current/userguide/toolchains.html)

## 근거와 대안

Spring Boot 4.1.4는 MyBatis Starter 4.1.0이 빌드 기준으로 삼은 Spring Boot 4.1 계열의 패치 릴리스입니다. Spring Boot 4.2 계열도 검토했고, 초기 구성에는 Starter의 빌드 기준과 같은 계열을 선택했습니다. Gradle의 배포 버전은 Wrapper로 고정합니다. [Spring Boot 4.1.4 릴리스](https://github.com/spring-projects/spring-boot/releases/tag/v4.1.4) · [MyBatis Starter 4.1.0 릴리스](https://github.com/mybatis/spring-boot-starter/releases/tag/mybatis-spring-boot-4.1.0) · [Gradle 8.14.9 릴리스](https://docs.gradle.org/8.14.9/release-notes.html)

Spring JDBC로도 같은 SQL을 실행할 수 있으며 Spring Data JPA에는 명시적 잠금 기능이 있습니다. 초기 프로젝트에서는 기관 조건, 계약 조회와 예약 갱신을 SQL에서 확인하고 유지하기 위해 MyBatis를 사용합니다. 단일 Gradle 모듈은 초기 빌드 구성과 통합 테스트 경로를 단순하게 유지합니다. API와 워커의 배포 단위는 [ADR-001](./ADR-001-application-deployment.md)에서 다룹니다.

## 검증 계획

1. Wrapper로 Java 21 빌드와 애플리케이션 기동을 확인합니다.
2. Testcontainers의 PostgreSQL에 Flyway 마이그레이션을 적용하고 DB 연결을 확인합니다.
3. 01의 기관 범위와 계약 제약, 02의 예약 경쟁과 롤백을 실제 PostgreSQL에서 재현합니다.

버전 선택의 근거는 공식 문서와 배포 메타데이터입니다. 애플리케이션과 DB의 실행 결과는 초기 환경 구성 및 각 기능 검증에 기록합니다. [Spring Boot 4.1.4 BOM](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.1.4/spring-boot-dependencies-4.1.4.pom)

## 재검토 조건

선택한 버전 조합의 지원이 종료되거나 초기 통합 검증에서 호환성 문제가 확인되면 버전을 다시 선택합니다. 컴파일 경계를 별도로 강제할 필요가 생기면 Gradle 모듈 구성을 재검토합니다.
