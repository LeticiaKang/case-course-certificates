# 초기 기술 스택과 후속 후보

초기 개발은 `backend` 단일 Gradle 모듈과 Java 21, Spring Boot 4.1.4, Gradle Wrapper 8.14.9, MyBatis Starter 4.1.0, PostgreSQL 18.7로 시작합니다. Flyway 12.4.0과 Testcontainers 2.0.5는 Spring Boot 4.1.4의 BOM이 관리하는 버전을 사용합니다. [ADR-003 · 기술 스택과 빌드 구성](../adr/ADR-003-initial-technology-stack.md)

`ADOPT`는 해당 단계의 도입 결정, `EXPERIMENT`는 비교 후보, `DEFER`는 조건 충족 시 재검토, `REJECT`는 현재 범위에서 제외하는 선택입니다.

| 기술 | 사용 목적 | 대안 | 도입 상태 | 근거 및 한계 | 도입 검토 시점 |
| --- | --- | --- | --- | --- | --- |
| Java 21, Spring Boot 4.1.4 | 애플리케이션 기동과 트랜잭션 구성 | 다른 JDK 지원 계열, 수동 구성 | ADOPT | IDE의 Gradle JVM과 Gradle Java toolchain을 프로젝트에서 21로 지정합니다. 플러그인과 의존성 조합은 실제 기동으로 확인합니다. | 초기 환경 구성 |
| Gradle Wrapper 8.14.9 | 개발과 CI 빌드 재현 | Maven Wrapper | ADOPT | Gradle 버전과 배포 ZIP의 SHA-256을 고정합니다. | 초기 환경 구성 |
| PostgreSQL 18.7 | 월 계약 제약, 한도와 발급 상태의 원본 | 다른 관계형 DB | ADOPT | 관계 제약과 업무 트랜잭션, DB 연결 간 경합을 실제 PostgreSQL에서 검증합니다. | 초기 환경 구성 |
| Flyway 12.4.0 | 스키마 변경 이력 재현 | 수동 DDL, Liquibase | ADOPT | 개발과 테스트에서 동일한 스키마 변경 순서를 사용합니다. PostgreSQL용 모듈을 함께 사용합니다. | 초기 환경 구성 |
| MyBatis Starter 4.1.0 | 명시적 SQL, 갱신 행 수와 매핑 제어 | Spring JDBC, Spring Data JPA | ADOPT | 기관 조건, 잠금과 조건부 갱신을 SQL에서 확인할 수 있습니다. 매퍼와 결과 매핑을 관리해야 합니다. | 01부터 |
| Spring JDBC | 명시적인 SQL과 적은 초기 설정 | MyBatis | DEFER | `JdbcClient` 또는 `JdbcTemplate`에서도 잠금과 갱신 건수를 제어할 수 있습니다. 복잡한 결과의 매핑과 일괄 처리 코드가 늘 수 있습니다. | 데이터 접근 방식 재검토 시 |
| Spring Data JPA | 객체 모델 사용과 일반 조회·저장 | MyBatis, Spring JDBC | DEFER | `@Lock`과 명시적 쿼리도 사용할 수 있습니다. 잠금 쿼리, flush 시점과 벌크 갱신 후의 영속성 컨텍스트를 확인해야 합니다. | 데이터 접근 방식 재검토 시 |
| DB 작업 테이블 | 재시작 후 작업 획득과 재처리 | Outbox와 브로커 | EXPERIMENT | 접수와 작업을 함께 저장하고 커밋된 작업을 DB에서 가져옵니다. 폴링 비용과 작업자 중단 후 재획득 조건을 설계해야 합니다. | Meeting 5, 03~04 |
| Transactional Outbox | DB 커밋 이후 발행 실패 복구 | DB 작업 테이블 직접 소비 | EXPERIMENT | 브로커를 쓰는 경우 접수와 이벤트 기록을 같이 커밋하고 발행은 재시도합니다. 브로커 수신 후 DB 기록이 실패하면 중복 발행할 수 있습니다. | Meeting 5, 03~04 |
| Redis Streams | 큐 전달과 소비자 그룹 | DB 작업 테이블, RabbitMQ | EXPERIMENT | 기존 실행 계획과 이어지며 소비자 그룹의 미확인 메시지를 확인할 수 있습니다. 보관·영속성·재획득·확인 시점을 운영 범위에 포함해야 합니다. | Meeting 5, 04 |
| RabbitMQ | 발행 확인과 소비 확인 | Redis Streams | DEFER | 발행 확인과 소비 확인을 활용할 수 있습니다. 별도 서비스와 큐·라우팅·재시도 정책의 운영 비용이 있습니다. | Meeting 5에서 브로커가 필요할 때 재비교 |
| Kafka | 이벤트 보존과 독립적인 소비 | Redis Streams, RabbitMQ | REJECT | 장기 이벤트 재생이나 여러 독립 소비자가 제품 요구가 되면 가치가 있습니다. 현재 PDF 작업 전달에서 이를 운영할 근거는 확인되지 않았습니다. | 이벤트 재생 요구가 생길 때 |
| 요청에서 동기 PDF 생성 | 접수 요청에서 결과 파일까지 생성 | 커밋 후 워커 | REJECT | 명단 크기와 파일 저장 실패가 접수 응답에 직접 영향을 줍니다. 커밋 뒤 복구할 작업 경계가 필요한 현재 흐름에는 비동기 처리를 검토합니다. | 작업 흐름 비교에서 제외 |
| `@Async` 또는 `@TransactionalEventListener` 단독 | 같은 JVM에서 실행 분리 또는 커밋 후 신호 | 영속 작업 기록 | REJECT | 자체적으로 프로세스 재시작 후 재생할 작업을 남기지 않습니다. 영속 기록을 읽도록 깨우는 보조 수단으로는 검토할 수 있습니다. | Meeting 5에서 보조 용도로 검토 |
| 로컬 파일 저장소, Apache PDFBox | 재현 가능한 PDF 렌더링과 보관 | 공유 디스크나 S3 호환 저장소, 다른 PDF 라이브러리 | EXPERIMENT | 로컬 실행의 의존 서비스를 줄일 수 있습니다. 한글 글꼴의 임베딩·배포 조건과 파일 저장 이후 DB 실패의 복구를 확인해야 합니다. | Meeting 5, 05 |
| MinIO 또는 S3 호환 저장소 | 복수 프로세스·호스트의 파일 접근 | 로컬 파일, 공유 디스크 | DEFER | 공유 파일 접근을 제공하며 별도 저장 서비스, 접근 권한과 정리 작업이 필요합니다. | 다중 호스트나 파일 공유 요구가 생길 때 |
| JUnit Jupiter, AssertJ, Mockito, Testcontainers 2.0.5 | 단위 시험과 재현 가능한 PostgreSQL 통합 시험 | 수동 실행, 별도 로컬 DB | ADOPT | 핵심 DB 제약과 경합은 개발용 DB와 분리한 PostgreSQL 컨테이너에서 확인합니다. | 초기 환경 구성과 01부터 |
| Awaitility | 비동기 결과를 제한 시간 안에 확인 | 래치 또는 직접 상태 조회 | EXPERIMENT | 비동기 완료를 기다리는 검증에 쓸 수 있습니다. 경쟁 요청의 실행 순서는 동기화 지점과 별도 연결로 제어합니다. | Meeting 6, 04부터 |
| Docker와 Docker Compose | 개발용 PostgreSQL 실행 | 직접 설치, 애플리케이션 포함 컨테이너 구성 | ADOPT | 초기 개발은 호스트에서 애플리케이션을 실행하고 Compose에서 PostgreSQL을 기동합니다. 초기화와 기동을 환경 구성 단계에서 확인합니다. | 초기 환경 구성 |
| Actuator, Micrometer | 기동 상태와 지연·작업 적체 확인 | 구조화 로그와 DB 상태 조회 | DEFER | 필요한 지표를 확인한 뒤 추가합니다. 워커 분리의 필요성은 API 지연·DB 대기·작업 적체를 함께 관측해 판단합니다. | Meeting 6에서 최소 지표 검토 |
| Prometheus, Grafana, k6 | 지표 저장과 대시보드, 부하 실험 | 기본 로그, 단일 재현 테스트 | DEFER | 운영 구성을 추가해야 합니다. 이 프로젝트의 정합성 재현과 별도 성능 실험의 범위를 정한 후 선택합니다. | 성능 실험 범위를 결정할 때 |

## 공식 문서로 확인한 호환 범위

- Spring Boot 4.1은 Java 21과 Gradle 8.14.9를 지원 범위에 포함합니다. MyBatis Starter 4.1.0의 릴리스는 Spring Boot 4.1.0을 빌드 기준으로 사용합니다. 초기 조합은 같은 4.1 계열의 Spring Boot 4.1.4를 사용합니다. [Spring Boot 4.1 시스템 요구사항](https://docs.spring.io/spring-boot/4.1/system-requirements.html) · [Spring Boot 4.1.4 릴리스](https://github.com/spring-projects/spring-boot/releases/tag/v4.1.4) · [MyBatis Starter 4.1.0 릴리스](https://github.com/mybatis/spring-boot-starter/releases/tag/mybatis-spring-boot-4.1.0)
- PostgreSQL 18은 공식 지원 계열입니다. Flyway의 PostgreSQL 문서는 PostgreSQL 18을 검증 버전으로 안내하며 `org.flywaydb:flyway-database-postgresql`을 데이터베이스용 모듈로 명시합니다. [PostgreSQL 버전 정책](https://www.postgresql.org/support/versioning/) · [Flyway PostgreSQL 문서](https://documentation.red-gate.com/fd/postgresql-database-277579325.html)
- Spring Boot 4.1.4 BOM은 Flyway 12.4.0, Testcontainers 2.0.5와 JUnit Jupiter 6.0.3을 관리합니다. PostgreSQL 통합 시험은 `org.testcontainers:testcontainers-postgresql`을 사용합니다. 현재 확인 범위는 공식 문서와 배포 메타데이터입니다. [Spring Boot 4.1.4 BOM](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.1.4/spring-boot-dependencies-4.1.4.pom) · [Testcontainers PostgreSQL 모듈](https://java.testcontainers.org/modules/databases/postgres/)

## 후속 선택에 필요한 증거

- 01에서는 MyBatis로 기관·과정·계약 월 조건을 확인합니다. 02에서는 실제 PostgreSQL에서 예약 갱신 결과와 후속 저장 실패 시의 전체 롤백을 검증합니다. [ADR-002 · 기관별 월 계약 모델](../adr/ADR-002-monthly-contract-model.md) · [PostgreSQL 행 잠금](https://www.postgresql.org/docs/18/explicit-locking.html#LOCKING-ROWS)
- 작업 전달은 DB에서 남은 작업을 재획득하는 흐름과 브로커를 통해 재전달하는 흐름의 장애 시점을 비교합니다. 완료 상태가 수량에 주는 효과는 두 흐름에서 한 번만 반영되어야 합니다. [Spring 트랜잭션 이벤트](https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html) · [Redis Streams](https://redis.io/docs/latest/develop/data-types/streams/) · [RabbitMQ 확인 정책](https://www.rabbitmq.com/docs/confirms)
- PDF 라이브러리와 글꼴은 샘플 문서를 생성해 한글 출력과 배포 조건을 검증합니다. 파일 저장 방식은 워커가 실행되는 위치와 API에서 제공할 접근 방식을 기준으로 고릅니다. [Apache PDFBox](https://pdfbox.apache.org/)
