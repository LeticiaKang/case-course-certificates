# 수료증 발급 설계

## Phase 4 설계 회의

- [요구사항과 MVP 범위 검토](./architecture/requirements-review.md)
- [시스템 아키텍처와 배포 대안](./architecture/system-overview.md)
- [확정 기술 스택과 후속 후보](./architecture/technology-stack.md)
- [ADR-001 · API와 PDF 워커의 배포 단위](./adr/ADR-001-application-deployment.md)
- [ADR-002 · 기관별 월 계약 모델](./adr/ADR-002-monthly-contract-model.md)
- [ADR-003 · 초기 기술 스택과 빌드 구성](./adr/ADR-003-initial-technology-stack.md)
- [설계 진행 기록](./development/progress.md)

## 커밋과 메시지 발행 사이의 실패

Redis Streams와 트랜잭셔널 아웃박스를 조합한 설계 후보입니다. 이 후보에서는 접수와 이벤트를 같은 DB 트랜잭션에 저장해, 커밋 직후 Redis 연결이 끊겨도 발행할 작업을 찾을 수 있도록 합니다. 작업 전달 방식은 Meeting 5에서 비교합니다.

| 사건 | 예약 수량 | 사용 수량 |
| --- | --- | --- |
| 1장 접수 | +1 | 유지 |
| 메시지 재발행 또는 PDF 재시도 | 유지 | 유지 |
| 첫 발급 완료 | −1 | +1 |
| 완료 전 최종 취소 | −1 | 유지 |
| 이미 처리한 완료 또는 취소 메시지 | 유지 | 유지 |

발행 후 기록 갱신에 실패하면 같은 이벤트가 다시 전송될 수 있습니다. 워커는 발급 ID별로 동일한 파일 경로를 사용하고 대기 상태에서 전환에 성공한 경우에만 수량을 갱신합니다. 상태 변경과 수량 갱신은 한 트랜잭션에서 처리합니다.

[검증 시나리오](../tests/)

[프로젝트 홈](../)
