# TaskFlow 개발 Task 목록

## 기술 스택
| 구분 | 기술 |
|------|------|
| Backend | Spring Boot + Java |
| Frontend (Web) | Thymeleaf |
| Frontend (App) | Flutter |
| Database | MySQL |
| Editor | Toast UI Editor |

## 라이브러리

### TaskFlow-Web (Spring Boot)
| 라이브러리 | 용도 |
|------------|------|
| Spring Web | REST API, 웹 MVC |
| Thymeleaf | 서버사이드 템플릿 |
| Spring Data JPA | 데이터베이스 ORM |
| MySQL Driver | MySQL 연결 |
| Lombok | 보일러플레이트 제거 |
| Validation | 입력값 검증 |
| Spring Security | 로그인/인증 |
| SpringDoc OpenAPI | API 문서 자동화 |
| QueryDSL | 동적 쿼리 (필터링) |
| MapStruct | Entity-DTO 변환 |
| Toast UI Editor | 리치 텍스트 에디터 |

### TaskFlow-App (Flutter)
| 라이브러리 | 용도 |
|------------|------|
| dio | HTTP API 호출 |
| provider / riverpod | 상태 관리 |
| flutter_quill / html_editor | 리치 텍스트 에디터 |
| cached_network_image | 이미지 캐싱 |
| image_picker | 이미지 선택/촬영 |

---

## Task 목록

### #1. 프로젝트 구조 설계 [pending]
- 워크스페이스/팀 구성 방식
- 프로젝트 생성 및 관리
- 권한 체계 (관리자, 멤버, 게스트)
- 프로젝트별 참여자 관리

### #2. 업무(태스크) 입력 필드 정의 [pending] - blocked by #1
- 기본 필드: 업무명, 등록자, 담당자(담당부서), 참조자(참조부서), 시작일, 마감일, 우선순위, 진행상태
- 진행상태 옵션: 요청 → 진행 → 피드백 → 완료 → 보류 (항목 커스텀 가능)
- 하위업무 (최대 5단계 중첩, 상위당 50개)
- 체크리스트 (TODO) 기능

### #3. 에디터 기능 구현 [pending] - blocked by #1
- 텍스트 서식: 굵게, 기울임, 밑줄, 취소선
- 이미지/파일 첨부 및 드래그 순서 변경
- 링크 삽입 및 자동 미리보기
- 멘션 기능: @사용자명, @ALL
- 해시태그: #태그명
- 엑셀 표 붙여넣기 (색상 유지)
- 스크린샷 붙여넣기 (Ctrl+V)

### #4. 뷰 타입 구현 [pending] - blocked by #2
- 리스트 뷰: 업무 목록 형태, 빠른 등록/수정
- 칸반보드: 상태별 컬럼으로 업무 흐름 시각화
- 간트차트: 일정 기반 타임라인 뷰
- 캘린더 뷰: 일정 관리

### #5. 그룹핑 및 필터링 기능 [pending] - blocked by #2
- 업무 그룹 (카테고리) 생성 및 관리
- 드래그로 업무 순서 변경
- 필터 옵션: 내 업무/요청한 업무, 진행상태, 우선순위, 시작일/마감일
- 간트차트 그룹핑: 상태, 마감일, 프로젝트 기준

### #6. 알림 시스템 구현 [pending] - blocked by #1
- 업무 할당/변경 알림
- 멘션 알림
- 마감일 리마인더
- 댓글/피드백 알림
- 읽음 확인 기능

### #7. 메신저/댓글 기능 [pending] - blocked by #1
- 프로젝트별 채팅
- 업무별 댓글/피드백
- 파일 공유
- 멘션 지원

### #8. 파일 관리 시스템 [pending] - blocked by #1
- 파일 업로드/다운로드
- 이미지 미리보기
- 프로젝트별 파일함
- 파일 버전 관리 (선택)

---

## 개발 순서 (권장)

```
1. 프로젝트 구조 설계
   ├── 2. 업무 입력 필드 정의
   │       ├── 4. 뷰 타입 구현
   │       └── 5. 그룹핑/필터링
   ├── 3. 에디터 기능
   ├── 6. 알림 시스템
   ├── 7. 메신저/댓글
   └── 8. 파일 관리
```
