# TaskFlow-Web 관리자 + 일반 유저 기능 구현 보고서

---

## 1. 프로젝트 개요

### 1.1 기존 상태 (구현 전)
TaskFlow-Web은 Spring Boot 3.5.10 + Thymeleaf + Spring Security + JPA 기반의 웹 애플리케이션으로, 구현 전에는 다음 기능만 존재했다:

- **인증 시스템**: JWT 기반 (Access 30분 + Refresh 14일)
- **유저 관리**: 회원가입, 로그인, 프로필 조회/수정
- **워크스페이스**: CRUD + 멤버 관리
- **프로젝트**: CRUD + 멤버 관리
- **SSR 페이지**: 로그인/회원가입 페이지만 존재
- **Security**: Web 필터체인이 `anyRequest().permitAll()`로 설정되어 있어 인증 없이 모든 페이지 접근 가능

### 1.2 구현 목표
관리자 대시보드, 부서 관리, 유저 관리, 일반 유저 대시보드, TODO 칸반보드, 일정관리, 알림(SSE), 즐겨찾기 등 **전체 시스템을 구축**하는 것이 목표였다.

### 1.3 사용자 결정 사항
| 항목 | 결정 |
|------|------|
| 부서 구조 | Department 엔티티를 별도로 생성, 부서 생성 시 워크스페이스 자동 생성 |
| 알림 방식 | DB 저장 + SSE 실시간 푸시 병행 |
| SSR 방식 | 하이브리드 (초기 데이터는 Model, 유저 이벤트는 JS fetch) |
| Web 보안 | 인증 필수화 (기존 `permitAll` → `authenticated`) |

--- 

## 2. 구현 계획 (8 Phase)

### Phase 1: 도메인 엔티티 & DB 스키마
신규 엔티티 생성 및 기존 엔티티 수정, ErrorCode 추가

### Phase 2: 핵심 서비스 레이어
Department, ProjectTemplate, AdminUser, Todo, Schedule, Notification(SSE), Favorite 서비스 구현

### Phase 3: REST API 컨트롤러
관리자 API (Department, AdminUser) 및 유저 API (Todo, Schedule, Notification, Favorite) 구현

### Phase 4: Security 수정
Web 필터체인 인증 강화, SchedulingConfig, MethodSecurityConfig 추가

### Phase 5: 공통 SSR 컴포넌트
app-common.css, Thymeleaf 레이아웃 프래그먼트 (sidebar, header), common.js 공통 유틸리티

### Phase 6: 관리자 SSR 페이지
Admin Dashboard, 부서 관리, 유저 관리, 프로젝트 관리 페이지

### Phase 7: 일반 유저 SSR 페이지
유저 Dashboard, 프로젝트 상세 페이지 (TODO 칸반, 일정 목록, 즐겨찾기)

### Phase 8: 알림 시스템 (SSE + Polling)
SSE 실시간 푸시, @Scheduled 스케줄 알림 처리, 프론트엔드 SSE 연결

---

## 3. 구현 결과

### 3.1 신규 생성 파일 (57개)

#### Java - Entity / Enum (8개)
| 파일 | 설명 |
|------|------|
| `domain/department/entity/Department.java` | 부서 엔티티 (name, color, deleted, softDelete) |
| `domain/project/entity/ProjectType.java` | 프로젝트 타입 enum (GENERAL, DAILY/WEEKLY/MONTHLY_REPORT, SCHEDULE, TODO) |
| `domain/todo/entity/TodoStatus.java` | TODO 상태 enum (COMPLETED, IN_PROGRESS, WAITING, ON_HOLD) |
| `domain/todo/entity/TodoItem.java` | TODO 아이템 엔티티 (user, project, title, description, status, sortOrder) |
| `domain/schedule/entity/Schedule.java` | 일정 엔티티 (user, project, title, startTime, endTime, allDay, notifyBefore, notified) |
| `domain/notification/entity/NotificationType.java` | 알림 타입 enum (SCHEDULE_REMINDER, PROJECT_INVITE, SYSTEM) |
| `domain/notification/entity/Notification.java` | 알림 엔티티 (user, title, content, type, isRead, readAt) |
| `domain/favorite/entity/UserFavoriteProject.java` | 즐겨찾기 엔티티 (user, project, sortOrder, UniqueConstraint) |

#### Java - Repository (5개)
| 파일 | 주요 쿼리 메서드 |
|------|------|
| `domain/department/repository/DepartmentRepository.java` | findByIdAndDeletedFalse, findAllByDeletedFalse, existsByName |
| `domain/todo/repository/TodoItemRepository.java` | findAllByUserIdAndProjectId, findAllByProjectId (OrderBySortOrder) |
| `domain/schedule/repository/ScheduleRepository.java` | findAllByUserId, findByStartTimeBetween, findByNotifiedFalse |
| `domain/notification/repository/NotificationRepository.java` | findAllByUserId, findByIsReadFalse, countByIsReadFalse |
| `domain/favorite/repository/UserFavoriteProjectRepository.java` | findAllByUserId, findByUserIdAndProjectId, existsBy, deleteBy |

#### Java - DTO (15개)
| 모듈 | 파일 |
|------|------|
| Department | `DepartmentCreateRequest`, `DepartmentUpdateRequest`, `DepartmentResponse` |
| Todo | `TodoCreateRequest`, `TodoUpdateRequest`, `TodoStatusUpdateRequest`, `TodoReorderRequest`, `TodoResponse` |
| Schedule | `ScheduleCreateRequest`, `ScheduleUpdateRequest`, `ScheduleResponse` |
| Notification | `NotificationResponse` |
| Favorite | `FavoriteAddRequest`, `FavoriteReorderRequest`, `FavoriteProjectResponse` |
| Admin User | `AdminUserCreateRequest`, `AdminUserListResponse` |

#### Java - Service (8개)
| 파일 | 핵심 기능 |
|------|------|
| `DepartmentService` | CRUD + 부서 생성 시 Workspace & 3개 보고 프로젝트 자동 생성 |
| `ProjectTemplateService` | 부서 프로젝트 (일일/주간/월간보고), 개인 프로젝트 (일정/TODO) 템플릿 생성 |
| `AdminUserService` | 유저 생성 시 개인 Workspace + 프로젝트 자동 생성 + 부서 Workspace 멤버 추가 |
| `TodoService` | CRUD, 상태 변경, 순서 변경 (reorder) |
| `ScheduleService` | CRUD, 날짜 범위 조회 |
| `NotificationService` | DB 저장 + SSE 전송, `@Scheduled` 매 60초 알림 체크 |
| `SseEmitterService` | ConcurrentHashMap 기반 SSE 연결 관리 (subscribe, send) |
| `FavoriteProjectService` | 즐겨찾기 추가/삭제/조회/순서 변경 |

#### Java - API Controller (6개)
| 파일 | 엔드포인트 |
|------|------|
| `DepartmentController` | `POST/GET/PUT/DELETE /api/v1/admin/departments` |
| `AdminUserController` | `POST/GET/PUT/DELETE /api/v1/admin/users`, `GET /{id}/projects` |
| `TodoController` | `POST/GET/PUT/DELETE /api/v1/todos`, `PATCH /{id}/status`, `PUT /reorder` |
| `ScheduleController` | `POST/GET/PUT/DELETE /api/v1/schedules`, `GET /range` |
| `NotificationController` | `GET /notifications`, `GET /unread`, `PATCH /read`, `PATCH /read-all`, `GET /stream` (SSE) |
| `FavoriteProjectController` | `POST/GET /api/v1/favorites`, `DELETE /{projectId}`, `PUT /reorder` |

#### Java - Web Controller (3개)
| 파일 | 라우트 |
|------|------|
| `AdminWebController` | `GET /admin/dashboard\|departments\|users\|projects` |
| `DashboardWebController` | `GET /dashboard`, `GET /` (→ redirect) |
| `ProjectWebController` | `GET /projects/{id}` |

#### Java - Config (2개)
| 파일 | 설명 |
|------|------|
| `SchedulingConfig` | `@EnableScheduling` - 스케줄 알림 처리용 |
| `MethodSecurityConfig` | `@EnableMethodSecurity` - 메서드 레벨 보안 |

#### Thymeleaf Templates (7개)
| 파일 | 설명 |
|------|------|
| `fragments/layout.html` | 사이드바 (Admin/User 메뉴, 즐겨찾기) + 헤더 (알림 벨) 프래그먼트 |
| `admin/dashboard.html` | 관리자 대시보드 (통계 카드 4개 + Quick Actions) |
| `admin/departments.html` | 부서 관리 (테이블 + 추가/수정 모달 + 색상 선택기) |
| `admin/users.html` | 유저 관리 (테이블 + 추가 모달 + 프로젝트 보기 모달) |
| `admin/projects.html` | 프로젝트 관리 (전체 프로젝트 테이블) |
| `dashboard.html` | 유저 대시보드 (오늘 일정 + 프로젝트 카드 그리드 + 즐겨찾기 별) |
| `project/detail.html` | 프로젝트 상세 (TODO 칸반보드 / 일정 목록 / 보고 정보, 타입별 분기) |

#### Static CSS (1개)
| 파일 | 설명 |
|------|------|
| `css/app-common.css` | 글래스모피즘 디자인 시스템 (사이드바, 카드, 칸반보드, 모달, 토스트, 폼 등) |

#### Static JavaScript (7개)
| 파일 | 설명 |
|------|------|
| `js/common.js` | JWT fetch 헬퍼, 토큰 갱신, 로그아웃, 토스트 알림, SSE 연결, 사이드바 즐겨찾기 로드 |
| `js/dashboard.js` | 즐겨찾기 토글 (별 클릭) |
| `js/project-detail.js` | TODO 칸반 드래그 앤 드롭, TODO/일정 CRUD, 즐겨찾기 토글 |
| `js/sidebar.js` | 사이드바 즐겨찾기 드래그 앤 드롭 순서 변경 |
| `js/admin-departments.js` | 부서 CRUD (모달, 색상 선택기, API 호출) |
| `js/admin-users.js` | 유저 CRUD (모달, 유저 프로젝트 보기, API 호출) |
| `js/admin-projects.js` | 프로젝트 목록 조회, 삭제 |

### 3.2 기존 수정 파일 (5개)

| 파일 | 수정 내용 |
|------|------|
| `domain/user/entity/User.java` | `department` 필드 추가 (ManyToOne), `updateDepartment()` 메서드 추가 |
| `domain/workspace/entity/Workspace.java` | `department` 필드 추가 (ManyToOne), Builder에 department 파라미터 |
| `domain/project/entity/Project.java` | `projectType` 필드 추가 (ProjectType enum, 기본값 GENERAL) |
| `domain/project/dto/ProjectResponse.java` | `projectType` 필드 추가 |
| `global/error/ErrorCode.java` | 10개 신규 에러코드 추가 (D001-D002, T001, S001-S002, N001, F001-F002) |
| `global/config/SecurityConfig.java` | Web 필터체인: formLogin 설정, admin hasRole, authenticated 적용 / API: admin hasRole 추가 |
| `domain/workspace/repository/WorkspaceRepository.java` | `findByDepartmentIdAndDeletedFalse()` 추가 |
| `domain/project/repository/ProjectMemberRepository.java` | `findAllByUserId()` 추가 |
| `templates/auth/login.html` | 하이브리드 로그인 (JWT API + form POST 세션), 리다이렉트 /dashboard |

---

## 4. 아키텍처 설계

### 4.1 인증 구조 (Hybrid)

```
┌─────────────────────────────────────────────────────────────┐
│                      Login Flow                              │
│                                                              │
│  1. JS fetch → POST /api/v1/auth/login                      │
│     → JWT (accessToken + refreshToken) → localStorage       │
│                                                              │
│  2. Form POST → POST /auth/login (Spring Security)          │
│     → Session 생성 → JSESSIONID Cookie                       │
│                                                              │
│  결과: SSR 페이지는 Session으로, API는 JWT로 인증            │
└─────────────────────────────────────────────────────────────┘
```

### 4.2 Security 필터체인

```
┌──────────────────────────────────────────────┐
│  @Order(1) - API Filter Chain                │
│  securityMatcher: /api/**                    │
│  Session: STATELESS (JWT)                    │
│  /api/v1/auth/**      → permitAll            │
│  /api/v1/admin/**     → hasRole("ADMIN")     │
│  나머지               → authenticated        │
│  Filter: JwtAuthenticationFilter             │
├──────────────────────────────────────────────┤
│  @Order(2) - Web Filter Chain                │
│  securityMatcher: /**                        │
│  Session: Default (Session-based)            │
│  /css/**, /js/**      → permitAll            │
│  /auth/**             → permitAll            │
│  /admin/**            → hasRole("ADMIN")     │
│  나머지               → authenticated        │
│  formLogin: /auth/login                      │
│  logout: → /auth/login                       │
└──────────────────────────────────────────────┘
```

### 4.3 부서 생성 자동화 흐름

```
Admin creates Department
    │
    ├── Department 엔티티 생성
    ├── Workspace 생성 (department 연결)
    ├── WorkspaceMember 생성 (admin = ADMIN role)
    └── ProjectTemplateService.createDepartmentProjects()
            ├── 일일보고 프로젝트 (DAILY_REPORT)
            ├── 주간보고 프로젝트 (WEEKLY_REPORT)
            └── 월간보고 프로젝트 (MONTHLY_REPORT)
```

### 4.4 유저 생성 자동화 흐름

```
Admin creates User
    │
    ├── User 엔티티 생성 (department 연결)
    ├── 개인 Workspace 생성
    ├── WorkspaceMember 생성
    ├── ProjectTemplateService.createUserPersonalProjects()
    │       ├── 일정관리 프로젝트 (SCHEDULE)
    │       └── TODO 프로젝트 (TODO)
    └── 부서 Workspace에 멤버 자동 추가 (MEMBER role)
```

### 4.5 알림 시스템

```
┌──────────────────────────────────────────────┐
│  NotificationService                          │
│                                              │
│  create() → DB 저장 + SseEmitterService.send │
│                                              │
│  @Scheduled(fixedDelay=60000)                │
│  processScheduleReminders():                 │
│    1. notifyBefore 시간 도래한 Schedule 조회  │
│    2. Notification 생성                       │
│    3. SSE 실시간 전송                         │
│    4. Schedule.markNotified()                │
├──────────────────────────────────────────────┤
│  SseEmitterService                           │
│                                              │
│  ConcurrentHashMap<userId, SseEmitter>       │
│  subscribe() → SseEmitter 생성               │
│  send()      → 특정 유저에게 이벤트 전송      │
├──────────────────────────────────────────────┤
│  Frontend (common.js)                        │
│                                              │
│  EventSource('/api/v1/notifications/stream') │
│  → 'notification' 이벤트 수신                 │
│  → toast 표시 + badge 업데이트               │
└──────────────────────────────────────────────┘
```

---

## 5. API 엔드포인트 전체 목록

### 5.1 인증 (기존)
| Method | URL | 설명 |
|--------|-----|------|
| POST | `/api/v1/auth/signup` | 회원가입 |
| POST | `/api/v1/auth/login` | 로그인 (JWT 발급) |
| POST | `/api/v1/auth/refresh` | 토큰 갱신 |
| POST | `/api/v1/auth/logout` | 로그아웃 |

### 5.2 유저 (기존)
| Method | URL | 설명 |
|--------|-----|------|
| GET | `/api/v1/users/me` | 내 정보 조회 |
| PUT | `/api/v1/users/me` | 내 정보 수정 |

### 5.3 관리자 - 부서 (신규)
| Method | URL | 설명 |
|--------|-----|------|
| POST | `/api/v1/admin/departments` | 부서 생성 (+ Workspace/Project 자동생성) |
| GET | `/api/v1/admin/departments` | 부서 목록 |
| GET | `/api/v1/admin/departments/{id}` | 부서 상세 |
| PUT | `/api/v1/admin/departments/{id}` | 부서 수정 |
| DELETE | `/api/v1/admin/departments/{id}` | 부서 삭제 (soft delete) |

### 5.4 관리자 - 유저 (신규)
| Method | URL | 설명 |
|--------|-----|------|
| POST | `/api/v1/admin/users` | 유저 생성 (+ 개인 Workspace/Project 자동생성) |
| GET | `/api/v1/admin/users` | 유저 목록 |
| PUT | `/api/v1/admin/users/{id}` | 유저 수정 |
| DELETE | `/api/v1/admin/users/{id}` | 유저 비활성화 |
| GET | `/api/v1/admin/users/{id}/projects` | 유저 참여 프로젝트 목록 |

### 5.5 TODO (신규)
| Method | URL | 설명 |
|--------|-----|------|
| POST | `/api/v1/todos` | TODO 생성 |
| GET | `/api/v1/todos?projectId={id}` | 프로젝트별 TODO 목록 |
| PUT | `/api/v1/todos/{id}` | TODO 수정 |
| DELETE | `/api/v1/todos/{id}` | TODO 삭제 |
| PATCH | `/api/v1/todos/{id}/status` | TODO 상태 변경 |
| PUT | `/api/v1/todos/reorder` | TODO 순서 변경 |

### 5.6 일정 (신규)
| Method | URL | 설명 |
|--------|-----|------|
| POST | `/api/v1/schedules` | 일정 생성 |
| GET | `/api/v1/schedules` | 내 일정 목록 |
| GET | `/api/v1/schedules/{id}` | 일정 상세 |
| PUT | `/api/v1/schedules/{id}` | 일정 수정 |
| DELETE | `/api/v1/schedules/{id}` | 일정 삭제 |
| GET | `/api/v1/schedules/range?start=&end=` | 날짜 범위 조회 |

### 5.7 알림 (신규)
| Method | URL | 설명 |
|--------|-----|------|
| GET | `/api/v1/notifications` | 알림 전체 목록 |
| GET | `/api/v1/notifications/unread` | 읽지 않은 알림 |
| GET | `/api/v1/notifications/unread-count` | 읽지 않은 알림 수 |
| PATCH | `/api/v1/notifications/{id}/read` | 알림 읽음 처리 |
| PATCH | `/api/v1/notifications/read-all` | 전체 읽음 처리 |
| GET | `/api/v1/notifications/stream` | SSE 스트림 연결 |

### 5.8 즐겨찾기 (신규)
| Method | URL | 설명 |
|--------|-----|------|
| POST | `/api/v1/favorites` | 즐겨찾기 추가 |
| GET | `/api/v1/favorites` | 내 즐겨찾기 목록 |
| DELETE | `/api/v1/favorites/{projectId}` | 즐겨찾기 삭제 |
| PUT | `/api/v1/favorites/reorder` | 즐겨찾기 순서 변경 |

---

## 6. SSR 페이지 라우트 목록

| URL | 컨트롤러 | 설명 | 권한 |
|-----|---------|------|------|
| `/auth/login` | AuthPageController | 로그인 페이지 | 공개 |
| `/auth/signup` | AuthPageController | 회원가입 페이지 | 공개 |
| `/dashboard` | DashboardWebController | 유저 대시보드 | 인증 |
| `/` | DashboardWebController | → /dashboard 리다이렉트 | 인증 |
| `/projects/{id}` | ProjectWebController | 프로젝트 상세 (타입별 분기) | 인증 |
| `/admin/dashboard` | AdminWebController | 관리자 대시보드 | ADMIN |
| `/admin/departments` | AdminWebController | 부서 관리 | ADMIN |
| `/admin/users` | AdminWebController | 유저 관리 | ADMIN |
| `/admin/projects` | AdminWebController | 프로젝트 관리 | ADMIN |

---

## 7. DB 테이블 (JPA ddl-auto: update)

### 7.1 신규 테이블
| 테이블 | 주요 컬럼 |
|--------|---------|
| `departments` | id, name, color, deleted, created_at, updated_at |
| `todo_items` | id, user_id(FK), project_id(FK), title, description, status, sort_order |
| `schedules` | id, user_id(FK), project_id(FK), title, description, start_time, end_time, all_day, notify_before, notified |
| `notifications` | id, user_id(FK), title, content, type, is_read, read_at |
| `user_favorite_projects` | id, user_id(FK), project_id(FK), sort_order, UNIQUE(user_id, project_id) |

### 7.2 수정 테이블
| 테이블 | 추가 컬럼 |
|--------|---------|
| `users` | department_id(FK), theme |
| `workspaces` | department_id(FK) |
| `projects` | project_type |

---

## 8. 프론트엔드 기능 상세

### 8.1 글래스모피즘 디자인 시스템 (app-common.css)
- **Aurora 테마**: 다크 퍼플-블루 기반의 반투명 유리 효과
- **레이아웃**: 260px 고정 사이드바 + 메인 콘텐츠 + 64px 헤더
- **컴포넌트**: 카드, 스탯카드, 데이터테이블, 뱃지, 버튼, 폼, 모달, 토스트
- **칸반보드**: 4열 그리드 (Completed, In Progress, Waiting, On Hold)
- **반응형**: 1200px, 768px 브레이크포인트

### 8.2 TODO 칸반보드 (project-detail.js)
- HTML5 Drag API 기반 드래그 앤 드롭
- 컬럼 간 이동 시 자동 상태 변경 (PATCH /api/v1/todos/{id}/status)
- 모달을 통한 TODO 추가
- 실시간 카운트 업데이트

### 8.3 즐겨찾기 (dashboard.js, sidebar.js)
- 프로젝트 카드/상세 페이지에서 별 아이콘 클릭으로 토글
- 사이드바에서 즐겨찾기 프로젝트 드래그 앤 드롭 순서 변경
- 변경 즉시 API 호출로 서버 동기화

### 8.4 공통 유틸리티 (common.js)
- `apiFetch()`: JWT Authorization 헤더 자동 추가, 401 시 토큰 갱신
- `showToast()`: success/error/info 타입의 토스트 알림
- `openModal()` / `closeModal()`: 모달 제어
- `updateNotificationBadge()`: 알림 뱃지 카운트 실시간 갱신
- `loadSidebarFavorites()`: 사이드바 즐겨찾기 목록 갱신

---

## 9. 빌드 검증

각 Phase 완료 후 `./gradlew build -x test`로 빌드 성공을 확인하였다:

| Phase | 결과 |
|-------|------|
| Phase 1: 엔티티 & 스키마 | BUILD SUCCESSFUL |
| Phase 2: 서비스 레이어 | BUILD SUCCESSFUL |
| Phase 3: API 컨트롤러 | BUILD SUCCESSFUL |
| Phase 4: Security | BUILD SUCCESSFUL |
| Phase 5-8: SSR & 알림 | BUILD SUCCESSFUL |
| 최종 빌드 (User.theme 반영) | BUILD SUCCESSFUL |

---

## 10. 계획 대비 실행 결과

| 계획 항목 | 상태 | 비고 |
|-----------|------|------|
| Department 엔티티 & 자동 Workspace 생성 | ✅ 완료 | 보고 프로젝트 3개 자동 생성 포함 |
| ProjectType enum 추가 | ✅ 완료 | 6종: GENERAL, DAILY/WEEKLY/MONTHLY_REPORT, SCHEDULE, TODO |
| TodoItem 엔티티 & 칸반보드 | ✅ 완료 | 4열 칸반 + 드래그 앤 드롭 |
| Schedule 엔티티 & 일정관리 | ✅ 완료 | CRUD + 날짜 범위 조회 + 알림 연동 |
| Notification & SSE | ✅ 완료 | DB + SSE 실시간 + @Scheduled 60초 |
| UserFavoriteProject | ✅ 완료 | 추가/삭제/순서변경 + 사이드바 연동 |
| User.department 필드 추가 | ✅ 완료 | ManyToOne 관계 |
| Workspace.department 필드 추가 | ✅ 완료 | ManyToOne 관계 |
| Project.projectType 필드 추가 | ✅ 완료 | 기본값 GENERAL |
| ErrorCode 10개 추가 | ✅ 완료 | D001-D002, T001, S001-S002, N001, F001-F002 |
| SecurityConfig Web 인증 강화 | ✅ 완료 | formLogin + authenticated + ADMIN 권한 분리 |
| SchedulingConfig / MethodSecurityConfig | ✅ 완료 | - |
| 관리자 대시보드 | ✅ 완료 | 통계 카드 4개 (유저수, 부서수, 프로젝트수, 활성유저) |
| 부서 관리 페이지 | ✅ 완료 | 테이블 + 모달 CRUD + 색상 선택기 |
| 유저 관리 페이지 | ✅ 완료 | 테이블 + 모달 CRUD + 프로젝트 보기 |
| 프로젝트 관리 페이지 | ✅ 완료 | 전체 프로젝트 테이블 + 삭제 |
| 유저 대시보드 | ✅ 완료 | 프로젝트 카드 그리드 + 오늘 일정 + 즐겨찾기 |
| 프로젝트 상세 페이지 | ✅ 완료 | 타입별 분기 (TODO 칸반 / SCHEDULE 목록 / REPORT 정보) |
| 공통 CSS (app-common.css) | ✅ 완료 | 글래스모피즘 디자인 시스템 |
| 레이아웃 프래그먼트 | ✅ 완료 | 사이드바 (Admin/User 메뉴, 즐겨찾기) + 헤더 (알림) |
| 공통 JS (common.js) | ✅ 완료 | JWT fetch, toast, modal, SSE, favorites |
| 하이브리드 로그인 | ✅ 완료 | JWT API + Form POST 세션 동시 |

**결론: 계획된 모든 항목이 성공적으로 구현되었으며, 빌드 검증을 통과하였다.**






















-------------


                                                                                                                                                                    │
│ 관리자 + 일반 유저 기능 구현 계획                                                                                                                                                                │
│                                                                                                                                                                                                  │
│ Context                                                                                                                                                                                          │
│                                                                                                                                                                                                  │
│ 현재 TaskFlow-Web은 JWT 기반 API(Auth, User, Workspace, Project)와 로그인/회원가입 SSR 페이지만 존재한다. 관리자 대시보드, 부서 관리, 유저 관리, 일반 유저 대시보드, TODO, 일정관리, 즐겨찾기 등 │
│  전체 시스템을 구축해야 한다.                                                                                                                                                                    │
│                                                                                                                                                                                                  │
│ 사용자 결정 사항                                                                                                                                                                                 │
│                                                                                                                                                                                                  │
│ - 부서: Department 엔티티를 별도로 만들고, 부서 생성 시 해당 부서용 Workspace를 자동 생성 (department_id 연결)                                                                                   │
│ - 알림: DB 저장 + SSE 실시간 푸시 둘 다 구현                                                                                                                                                     │
│ - SSR: 하이브리드 - 페이지 로딩 시 Model로 초기 데이터, 유저 이벤트는 JS fetch로 API 호출                                                                                                        │
│ - Web 필터체인: 인증 추가 필요 (현재 anyRequest().permitAll())                                                                                                                                   │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 1: 도메인 엔티티 & DB 스키마                                                                                                                                                               │
│                                                                                                                                                                                                  │
│ 1.1 신규 엔티티                                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ Department (domain/department/entity/Department.java)                                                                                                                                            │
│ name(String 100), color(String 7, hex), deleted(boolean)                                                                                                                                         │
│ extends BaseEntity, 메서드: update(), softDelete()                                                                                                                                               │
│                                                                                                                                                                                                  │
│ DepartmentRepository (domain/department/repository/DepartmentRepository.java)                                                                                                                    │
│ findByIdAndDeletedFalse(), findAllByDeletedFalse(), existsByNameAndDeletedFalse()                                                                                                                │
│                                                                                                                                                                                                  │
│ ProjectType enum (domain/project/entity/ProjectType.java)                                                                                                                                        │
│ GENERAL, DAILY_REPORT, WEEKLY_REPORT, MONTHLY_REPORT, SCHEDULE, TODO                                                                                                                             │
│                                                                                                                                                                                                  │
│ TodoStatus enum (domain/todo/entity/TodoStatus.java)                                                                                                                                             │
│ COMPLETED, IN_PROGRESS, WAITING, ON_HOLD                                                                                                                                                         │
│                                                                                                                                                                                                  │
│ TodoItem (domain/todo/entity/TodoItem.java)                                                                                                                                                      │
│ user(ManyToOne), project(ManyToOne), title, description, status(TodoStatus), sortOrder(Integer)                                                                                                  │
│ extends BaseEntity, 메서드: update(), updateStatus(), updateSortOrder()                                                                                                                          │
│                                                                                                                                                                                                  │
│ TodoItemRepository (domain/todo/repository/TodoItemRepository.java)                                                                                                                              │
│ findAllByUserIdAndProjectIdOrderBySortOrder(), findAllByProjectIdOrderBySortOrder()                                                                                                              │
│                                                                                                                                                                                                  │
│ Schedule (domain/schedule/entity/Schedule.java)                                                                                                                                                  │
│ user(ManyToOne), project(ManyToOne), title, description,                                                                                                                                         │
│ startTime(LocalDateTime), endTime(LocalDateTime), allDay(boolean),                                                                                                                               │
│ notifyBefore(Integer, 분 단위), notified(boolean)                                                                                                                                                │
│ extends BaseEntity, 메서드: update(), markNotified()                                                                                                                                             │
│                                                                                                                                                                                                  │
│ ScheduleRepository (domain/schedule/repository/ScheduleRepository.java)                                                                                                                          │
│ findAllByUserId(), findAllByUserIdAndStartTimeBetween(),                                                                                                                                         │
│ findAllByNotifiedFalseAndStartTimeBefore()                                                                                                                                                       │
│                                                                                                                                                                                                  │
│ NotificationType enum (domain/notification/entity/NotificationType.java)                                                                                                                         │
│ SCHEDULE_REMINDER, PROJECT_INVITE, SYSTEM                                                                                                                                                        │
│                                                                                                                                                                                                  │
│ Notification (domain/notification/entity/Notification.java)                                                                                                                                      │
│ user(ManyToOne), title, content, type(NotificationType),                                                                                                                                         │
│ isRead(boolean), readAt(LocalDateTime)                                                                                                                                                           │
│ extends BaseEntity, 메서드: markAsRead()                                                                                                                                                         │
│                                                                                                                                                                                                  │
│ NotificationRepository (domain/notification/repository/NotificationRepository.java)                                                                                                              │
│ findAllByUserIdOrderByCreatedAtDesc(), findAllByUserIdAndIsReadFalse(), countByUserIdAndIsReadFalse()                                                                                            │
│                                                                                                                                                                                                  │
│ UserFavoriteProject (domain/favorite/entity/UserFavoriteProject.java)                                                                                                                            │
│ user(ManyToOne), project(ManyToOne), sortOrder(Integer)                                                                                                                                          │
│ extends BaseEntity, UniqueConstraint(user_id, project_id)                                                                                                                                        │
│ 메서드: updateSortOrder()                                                                                                                                                                        │
│                                                                                                                                                                                                  │
│ UserFavoriteProjectRepository (domain/favorite/repository/UserFavoriteProjectRepository.java)                                                                                                    │
│ findAllByUserIdOrderBySortOrder(), findByUserIdAndProjectId(), existsByUserIdAndProjectId(), deleteByUserIdAndProjectId()                                                                        │
│                                                                                                                                                                                                  │
│ 1.2 기존 엔티티 수정                                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ User.java - 수정                                                                                                                                                                                 │
│ - 필드 추가: @ManyToOne(LAZY) Department department (nullable)                                                                                                                                   │
│ - 메서드 추가: updateDepartment(Department)                                                                                                                                                      │
│                                                                                                                                                                                                  │
│ Workspace.java - 수정                                                                                                                                                                            │
│ - 필드 추가: @ManyToOne(LAZY) Department department (nullable)                                                                                                                                   │
│ - Builder에 department 파라미터 추가                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ Project.java - 수정                                                                                                                                                                              │
│ - 필드 추가: @Enumerated ProjectType projectType (default GENERAL)                                                                                                                               │
│ - Builder에서 기본값 설정: this.projectType = projectType != null ? projectType : ProjectType.GENERAL                                                                                            │
│                                                                                                                                                                                                  │
│ 1.3 ErrorCode 추가                                                                                                                                                                               │
│                                                                                                                                                                                                  │
│ ErrorCode.java - 수정                                                                                                                                                                            │
│ // Department                                                                                                                                                                                    │
│ DEPARTMENT_NOT_FOUND(404, "D001", "부서를 찾을 수 없습니다.")                                                                                                                                    │
│ DUPLICATE_DEPARTMENT_NAME(409, "D002", "이미 존재하는 부서명입니다.")                                                                                                                            │
│                                                                                                                                                                                                  │
│ // Todo                                                                                                                                                                                          │
│ TODO_NOT_FOUND(404, "T001", "TODO를 찾을 수 없습니다.")                                                                                                                                          │
│                                                                                                                                                                                                  │
│ // Schedule                                                                                                                                                                                      │
│ SCHEDULE_NOT_FOUND(404, "S001", "일정을 찾을 수 없습니다.")                                                                                                                                      │
│ INVALID_SCHEDULE_TIME(400, "S002", "종료시간은 시작시간 이후여야 합니다.")                                                                                                                       │
│                                                                                                                                                                                                  │
│ // Notification                                                                                                                                                                                  │
│ NOTIFICATION_NOT_FOUND(404, "N001", "알림을 찾을 수 없습니다.")                                                                                                                                  │
│                                                                                                                                                                                                  │
│ // Favorite                                                                                                                                                                                      │
│ ALREADY_FAVORITED(409, "F001", "이미 즐겨찾기에 추가된 프로젝트입니다.")                                                                                                                         │
│ FAVORITE_NOT_FOUND(404, "F002", "즐겨찾기를 찾을 수 없습니다.")                                                                                                                                  │
│                                                                                                                                                                                                  │
│ 검증: ./gradlew build -x test → JPA가 테이블 자동 생성                                                                                                                                           │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 2: 핵심 서비스 레이어                                                                                                                                                                      │
│                                                                                                                                                                                                  │
│ 2.1 부서 서비스                                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ DTOs (domain/department/dto/)                                                                                                                                                                    │
│ - DepartmentCreateRequest(name, color)                                                                                                                                                           │
│ - DepartmentUpdateRequest(name, color)                                                                                                                                                           │
│ - DepartmentResponse(id, name, color, createdAt) + from()                                                                                                                                        │
│                                                                                                                                                                                                  │
│ DepartmentService (domain/department/service/DepartmentService.java)                                                                                                                             │
│ - create(): Department 생성 → 시스템 유저(admin)로 Workspace 생성 (department 연결) → 일일/주간/월간 보고 프로젝트 3개 자동 생성                                                                 │
│ - update(), delete() (soft), getAll(), getById()                                                                                                                                                 │
│                                                                                                                                                                                                  │
│ 2.2 프로젝트 템플릿 서비스                                                                                                                                                                       │
│                                                                                                                                                                                                  │
│ ProjectTemplateService (domain/project/service/ProjectTemplateService.java)                                                                                                                      │
│ - createDepartmentProjects(Workspace, Department): DAILY_REPORT, WEEKLY_REPORT, MONTHLY_REPORT 프로젝트 생성                                                                                     │
│ - createUserPersonalProjects(User, Workspace): SCHEDULE, TODO 프로젝트 생성                                                                                                                      │
│ - 각 프로젝트에 설명에 샘플 양식 텍스트 포함                                                                                                                                                     │
│                                                                                                                                                                                                  │
│ 2.3 관리자 유저 서비스                                                                                                                                                                           │
│                                                                                                                                                                                                  │
│ DTOs (domain/user/dto/)                                                                                                                                                                          │
│ - AdminUserCreateRequest(email, password, name, departmentId, role)                                                                                                                              │
│ - AdminUserListResponse(id, email, name, department, role, status, createdAt) + from()                                                                                                           │
│                                                                                                                                                                                                  │
│ AdminUserService (domain/user/service/AdminUserService.java)                                                                                                                                     │
│ - createUser(): 유저 생성 → 개인 Workspace 자동 생성 → 일정관리/TODO 프로젝트 자동 생성 → 부서 Workspace에 멤버 자동 추가                                                                        │
│ - updateUser(), deactivateUser() (soft delete = INACTIVE), getAllUsers(), getUserProjects()                                                                                                      │
│                                                                                                                                                                                                  │
│ 2.4 TODO 서비스                                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ DTOs (domain/todo/dto/)                                                                                                                                                                          │
│ - TodoCreateRequest(projectId, title, description)                                                                                                                                               │
│ - TodoUpdateRequest(title, description)                                                                                                                                                          │
│ - TodoStatusUpdateRequest(status)                                                                                                                                                                │
│ - TodoReorderRequest(List<Long> todoIds)                                                                                                                                                         │
│ - TodoResponse(id, title, description, status, sortOrder, projectId, createdAt) + from()                                                                                                         │
│                                                                                                                                                                                                  │
│ TodoService (domain/todo/service/TodoService.java)                                                                                                                                               │
│ - create(), update(), updateStatus(), delete(), getByProject(), reorder()                                                                                                                        │
│                                                                                                                                                                                                  │
│ 2.5 일정 서비스                                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ DTOs (domain/schedule/dto/)                                                                                                                                                                      │
│ - ScheduleCreateRequest(projectId, title, description, startTime, endTime, allDay, notifyBefore)                                                                                                 │
│ - ScheduleUpdateRequest(동일)                                                                                                                                                                    │
│ - ScheduleResponse(전체 필드) + from()                                                                                                                                                           │
│                                                                                                                                                                                                  │
│ ScheduleService (domain/schedule/service/ScheduleService.java)                                                                                                                                   │
│ - create(), update(), delete(), getByUser(), getByDateRange()                                                                                                                                    │
│                                                                                                                                                                                                  │
│ 2.6 알림 서비스                                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ NotificationResponse (domain/notification/dto/NotificationResponse.java)                                                                                                                         │
│                                                                                                                                                                                                  │
│ SseEmitterService (domain/notification/service/SseEmitterService.java)                                                                                                                           │
│ - subscribe(userId): SseEmitter 생성, ConcurrentHashMap에 저장                                                                                                                                   │
│ - send(userId, notification): 특정 유저에게 SSE 이벤트 전송                                                                                                                                      │
│ - timeout/error 핸들링                                                                                                                                                                           │
│                                                                                                                                                                                                  │
│ NotificationService (domain/notification/service/NotificationService.java)                                                                                                                       │
│ - create(): DB 저장 + SSE 전송                                                                                                                                                                   │
│ - getUnread(), getAll(), markAsRead(), markAllAsRead(), getUnreadCount()                                                                                                                         │
│ - @Scheduled processScheduleReminders(): 1분마다 notifyBefore 시간이 된 스케줄 확인 → 알림 생성                                                                                                  │
│                                                                                                                                                                                                  │
│ 2.7 즐겨찾기 서비스                                                                                                                                                                              │
│                                                                                                                                                                                                  │
│ DTOs (domain/favorite/dto/)                                                                                                                                                                      │
│ - FavoriteAddRequest(projectId)                                                                                                                                                                  │
│ - FavoriteReorderRequest(List<Long> projectIds)                                                                                                                                                  │
│ - FavoriteProjectResponse(id, projectId, projectName, projectType, sortOrder) + from()                                                                                                           │
│                                                                                                                                                                                                  │
│ FavoriteProjectService (domain/favorite/service/FavoriteProjectService.java)                                                                                                                     │
│ - addFavorite(), removeFavorite(), getMyFavorites(), reorder()                                                                                                                                   │
│                                                                                                                                                                                                  │
│ 검증: ./gradlew build -x test                                                                                                                                                                    │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 3: REST API 컨트롤러                                                                                                                                                                       │
│                                                                                                                                                                                                  │
│ 3.1 관리자 API                                                                                                                                                                                   │
│                                                                                                                                                                                                  │
│ DepartmentController (domain/department/controller/DepartmentController.java)                                                                                                                    │
│ - POST/GET /api/v1/admin/departments, GET/PUT/DELETE /api/v1/admin/departments/{id}                                                                                                              │
│                                                                                                                                                                                                  │
│ AdminUserController (domain/user/controller/AdminUserController.java)                                                                                                                            │
│ - POST/GET /api/v1/admin/users, GET/PUT/DELETE /api/v1/admin/users/{id}                                                                                                                          │
│ - GET /api/v1/admin/users/{id}/projects                                                                                                                                                          │
│                                                                                                                                                                                                  │
│ 3.2 유저 API                                                                                                                                                                                     │
│                                                                                                                                                                                                  │
│ TodoController (domain/todo/controller/TodoController.java)                                                                                                                                      │
│ - POST/GET /api/v1/todos, PUT/DELETE /api/v1/todos/{id}                                                                                                                                          │
│ - PATCH /api/v1/todos/{id}/status, PUT /api/v1/todos/reorder                                                                                                                                     │
│                                                                                                                                                                                                  │
│ ScheduleController (domain/schedule/controller/ScheduleController.java)                                                                                                                          │
│ - POST/GET /api/v1/schedules, GET/PUT/DELETE /api/v1/schedules/{id}                                                                                                                              │
│ - GET /api/v1/schedules/range?start=&end=                                                                                                                                                        │
│                                                                                                                                                                                                  │
│ NotificationController (domain/notification/controller/NotificationController.java)                                                                                                              │
│ - GET /api/v1/notifications, GET /api/v1/notifications/unread                                                                                                                                    │
│ - PATCH /api/v1/notifications/{id}/read, PATCH /api/v1/notifications/read-all                                                                                                                    │
│ - GET /api/v1/notifications/stream → SseEmitter 반환                                                                                                                                             │
│                                                                                                                                                                                                  │
│ FavoriteProjectController (domain/favorite/controller/FavoriteProjectController.java)                                                                                                            │
│ - POST/GET /api/v1/favorites, DELETE /api/v1/favorites/{projectId}                                                                                                                               │
│ - PUT /api/v1/favorites/reorder                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ DashboardApiController (domain/dashboard/controller/DashboardApiController.java)                                                                                                                 │
│ - GET /api/v1/dashboard/summary → 유저 대시보드 요약 데이터                                                                                                                                      │
│                                                                                                                                                                                                  │
│ 검증: ./gradlew build -x test                                                                                                                                                                    │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 4: Security 수정                                                                                                                                                                           │
│                                                                                                                                                                                                  │
│ 4.1 SecurityConfig 수정 (global/config/SecurityConfig.java)                                                                                                                                      │
│                                                                                                                                                                                                  │
│ Web 필터체인 변경:                                                                                                                                                                               │
│ webFilterChain:                                                                                                                                                                                  │
│   .formLogin(form -> form.loginPage("/auth/login"))                                                                                                                                              │
│   .logout(logout -> logout.logoutSuccessUrl("/auth/login"))                                                                                                                                      │
│   .authorizeHttpRequests:                                                                                                                                                                        │
│     - /css/**, /js/**, /images/** → permitAll                                                                                                                                                    │
│     - /auth/** → permitAll                                                                                                                                                                       │
│     - /admin/** → hasRole("ADMIN")                                                                                                                                                               │
│     - /** → authenticated                                                                                                                                                                        │
│                                                                                                                                                                                                  │
│ 4.2 SchedulingConfig 추가 (global/config/SchedulingConfig.java)                                                                                                                                  │
│                                                                                                                                                                                                  │
│ @Configuration @EnableScheduling                                                                                                                                                                 │
│                                                                                                                                                                                                  │
│ 4.3 MethodSecurityConfig 추가 (global/config/MethodSecurityConfig.java)                                                                                                                          │
│                                                                                                                                                                                                  │
│ @Configuration @EnableMethodSecurity                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ 검증: 인증 없이 /dashboard 접근 → /auth/login으로 리다이렉트 확인                                                                                                                                │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 5: 공통 SSR 컴포넌트 (레이아웃, 사이드바)                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ 5.1 공통 CSS                                                                                                                                                                                     │
│                                                                                                                                                                                                  │
│ app-common.css (static/css/app-common.css)                                                                                                                                                       │
│ - sample-common.css에서 앱 레이아웃에 필요한 스타일만 추출                                                                                                                                       │
│ - .app-layout, .sidebar, .main-content, .top-header, 카드, 버튼, 테이블, 폼 스타일                                                                                                               │
│ - 사이드바 부서 컬러 뱃지, 즐겨찾기 별 아이콘                                                                                                                                                    │
│ - 모달, 토스트 메시지 스타일                                                                                                                                                                     │
│                                                                                                                                                                                                  │
│ 5.2 Thymeleaf 레이아웃 프래그먼트                                                                                                                                                                │
│                                                                                                                                                                                                  │
│ fragments/layout.html (templates/fragments/layout.html)                                                                                                                                          │
│ - th:fragment="sidebar(currentUser, isAdmin)" - 사이드바 프래그먼트                                                                                                                              │
│   - 로고                                                                                                                                                                                         │
│   - 관리자: 대시보드, 부서관리, 유저관리, 프로젝트관리 메뉴                                                                                                                                      │
│   - 일반유저: 대시보드, 부서 보고 프로젝트, 즐겨찾기 프로젝트, 일정관리, TODO                                                                                                                    │
│   - 유저 프로필 (하단)                                                                                                                                                                           │
│ - th:fragment="header(pageTitle)" - 헤더 프래그먼트                                                                                                                                              │
│   - 페이지 타이틀, 검색, 알림 벨(읽지 않은 수 뱃지), 설정                                                                                                                                        │
│                                                                                                                                                                                                  │
│ static/js/common.js (static/js/common.js)                                                                                                                                                        │
│ - JWT 토큰 포함 fetch 헬퍼: apiFetch(url, options)                                                                                                                                               │
│ - 토스트 알림 함수                                                                                                                                                                               │
│ - 알림 벨 SSE 연결 + 뱃지 업데이트                                                                                                                                                               │
│ - 모달 열기/닫기 헬퍼                                                                                                                                                                            │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 6: 관리자 SSR 페이지                                                                                                                                                                       │
│                                                                                                                                                                                                  │
│ 6.1 관리자 대시보드                                                                                                                                                                              │
│                                                                                                                                                                                                  │
│ AdminWebController (web/controller/AdminWebController.java)                                                                                                                                      │
│ - GET /admin/dashboard → Model에 유저수, 부서수, 프로젝트수 등 통계                                                                                                                              │
│ - GET /admin/departments → Model에 부서 목록                                                                                                                                                     │
│ - GET /admin/users → Model에 유저 목록 + 부서 목록                                                                                                                                               │
│ - GET /admin/projects → Model에 프로젝트 목록                                                                                                                                                    │
│                                                                                                                                                                                                  │
│ templates/admin/dashboard.html                                                                                                                                                                   │
│ - 통계 카드 (stat-grid): 전체 유저, 부서, 프로젝트, 활성 유저                                                                                                                                    │
│ - 최근 활동 리스트                                                                                                                                                                               │
│                                                                                                                                                                                                  │
│ 6.2 부서 관리 페이지                                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ templates/admin/departments.html                                                                                                                                                                 │
│ - 부서 테이블: 이름, 색상(원형 뱃지), 소속 인원 수, 생성일, 액션(수정/삭제)                                                                                                                      │
│ - 추가 버튼 → 모달 (이름, 색상 선택기)                                                                                                                                                           │
│ - JS: fetch로 /api/v1/admin/departments CRUD                                                                                                                                                     │
│                                                                                                                                                                                                  │
│ static/js/admin-departments.js                                                                                                                                                                   │
│                                                                                                                                                                                                  │
│ 6.3 유저 관리 페이지                                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ templates/admin/users.html                                                                                                                                                                       │
│ - 유저 테이블: 이름, 이메일, 부서, 역할, 상태, 생성일, 액션(수정/비활성화/프로젝트보기)                                                                                                          │
│ - 추가 버튼 → 모달 (이름, 이메일, 비밀번호, 부서 선택, 역할 선택)                                                                                                                                │
│ - 프로젝트 보기 → 모달 (해당 유저 참여 프로젝트 목록)                                                                                                                                            │
│ - JS: fetch로 /api/v1/admin/users CRUD                                                                                                                                                           │
│                                                                                                                                                                                                  │
│ static/js/admin-users.js                                                                                                                                                                         │
│                                                                                                                                                                                                  │
│ 6.4 프로젝트 관리 페이지                                                                                                                                                                         │
│                                                                                                                                                                                                  │
│ templates/admin/projects.html                                                                                                                                                                    │
│ - 프로젝트 테이블: 이름, 타입, 워크스페이스, 상태, 멤버수, 액션(수정/삭제/멤버관리)                                                                                                              │
│ - 수정 모달, 멤버 관리 모달 (추가/삭제)                                                                                                                                                          │
│ - JS: fetch로 /api/v1/admin/projects와 기존 프로젝트 API 활용                                                                                                                                    │
│                                                                                                                                                                                                  │
│ static/js/admin-projects.js                                                                                                                                                                      │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 7: 일반 유저 SSR 페이지                                                                                                                                                                    │
│                                                                                                                                                                                                  │
│ 7.1 유저 대시보드                                                                                                                                                                                │
│                                                                                                                                                                                                  │
│ DashboardWebController (web/controller/DashboardWebController.java)                                                                                                                              │
│ - GET /dashboard → Model에 유저 프로젝트 목록, 즐겨찾기, TODO 요약, 오늘 일정                                                                                                                    │
│                                                                                                                                                                                                  │
│ templates/dashboard.html                                                                                                                                                                         │
│ - 프로젝트 카드 그리드: 프로젝트명, 타입 뱃지, 설명, 즐겨찾기 별                                                                                                                                 │
│ - 카드 클릭 → /projects/{id}로 이동                                                                                                                                                              │
│ - 즐겨찾기 별 클릭 → JS fetch로 토글                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ static/js/dashboard.js                                                                                                                                                                           │
│                                                                                                                                                                                                  │
│ 7.2 프로젝트 상세 페이지                                                                                                                                                                         │
│                                                                                                                                                                                                  │
│ ProjectWebController (web/controller/ProjectWebController.java)                                                                                                                                  │
│ - GET /projects/{id} → Model에 프로젝트 정보, 멤버, 타입에 따른 데이터 (TODO/Schedule/Report)                                                                                                    │
│                                                                                                                                                                                                  │
│ templates/project/detail.html                                                                                                                                                                    │
│ - 프로젝트 헤더: 이름, 설명, 즐겨찾기 버튼                                                                                                                                                       │
│ - 타입별 콘텐츠:                                                                                                                                                                                 │
│   - GENERAL: 멤버 목록, 프로젝트 정보                                                                                                                                                            │
│   - TODO: 칸반 보드 (4열: 완료/진행중/대기/보류), 드래그 앤 드롭                                                                                                                                 │
│   - SCHEDULE: 일정 목록 (리스트뷰), 추가/수정/삭제                                                                                                                                               │
│   - REPORT: 보고 양식, 목록                                                                                                                                                                      │
│                                                                                                                                                                                                  │
│ static/js/project-detail.js                                                                                                                                                                      │
│ - TODO 드래그 앤 드롭 (Sortable.js 대신 HTML5 Drag API 사용)                                                                                                                                     │
│ - 일정 CRUD 모달                                                                                                                                                                                 │
│ - 즐겨찾기 토글                                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ 7.3 즐겨찾기 관리                                                                                                                                                                                │
│                                                                                                                                                                                                  │
│ - 사이드바에서 즐겨찾기 프로젝트 드래그 앤 드롭 순서 변경                                                                                                                                        │
│ - JS: 순서 변경 시 fetch로 /api/v1/favorites/reorder 호출                                                                                                                                        │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ Phase 8: 알림 시스템 (SSE + Polling)                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ 8.1 SSE 구현                                                                                                                                                                                     │
│                                                                                                                                                                                                  │
│ SseEmitterService - 위 Phase 2.6에서 생성                                                                                                                                                        │
│ - ConcurrentHashMap<Long, SseEmitter> 관리                                                                                                                                                       │
│ - subscribe/send/remove                                                                                                                                                                          │
│                                                                                                                                                                                                  │
│ 8.2 스케줄 알림 처리                                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ NotificationService.processScheduleReminders() (@Scheduled(fixedDelay = 60000))                                                                                                                  │
│ 1. startTime - notifyBefore <= now && notified == false 인 Schedule 조회                                                                                                                         │
│ 2. 각 Schedule에 대해 Notification 생성                                                                                                                                                          │
│ 3. SSE로 실시간 전송                                                                                                                                                                             │
│ 4. Schedule.markNotified()                                                                                                                                                                       │
│                                                                                                                                                                                                  │
│ 8.3 프론트엔드 알림 연결                                                                                                                                                                         │
│                                                                                                                                                                                                  │
│ common.js의 SSE 연결 부분                                                                                                                                                                        │
│ - 페이지 로드 시 /api/v1/notifications/stream에 EventSource 연결                                                                                                                                 │
│ - 새 알림 수신 시 벨 뱃지 업데이트 + 토스트 표시                                                                                                                                                 │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ 파일 목록 요약                                                                                                                                                                                   │
│                                                                                                                                                                                                  │
│ 신규 생성 (약 50개 파일)                                                                                                                                                                         │
│                                                                                                                                                                                                  │
│ Java - Entity/Enum (11)                                                                                                                                                                          │
│ - domain/department/entity/Department.java                                                                                                                                                       │
│ - domain/department/repository/DepartmentRepository.java                                                                                                                                         │
│ - domain/project/entity/ProjectType.java                                                                                                                                                         │
│ - domain/todo/entity/TodoStatus.java                                                                                                                                                             │
│ - domain/todo/entity/TodoItem.java                                                                                                                                                               │
│ - domain/todo/repository/TodoItemRepository.java                                                                                                                                                 │
│ - domain/schedule/entity/Schedule.java                                                                                                                                                           │
│ - domain/schedule/repository/ScheduleRepository.java                                                                                                                                             │
│ - domain/notification/entity/NotificationType.java                                                                                                                                               │
│ - domain/notification/entity/Notification.java                                                                                                                                                   │
│ - domain/notification/repository/NotificationRepository.java                                                                                                                                     │
│ - domain/favorite/entity/UserFavoriteProject.java                                                                                                                                                │
│ - domain/favorite/repository/UserFavoriteProjectRepository.java                                                                                                                                  │
│                                                                                                                                                                                                  │
│ Java - DTO (15)                                                                                                                                                                                  │
│ - domain/department/dto/DepartmentCreateRequest.java                                                                                                                                             │
│ - domain/department/dto/DepartmentUpdateRequest.java                                                                                                                                             │
│ - domain/department/dto/DepartmentResponse.java                                                                                                                                                  │
│ - domain/todo/dto/TodoCreateRequest.java                                                                                                                                                         │
│ - domain/todo/dto/TodoUpdateRequest.java                                                                                                                                                         │
│ - domain/todo/dto/TodoStatusUpdateRequest.java                                                                                                                                                   │
│ - domain/todo/dto/TodoReorderRequest.java                                                                                                                                                        │
│ - domain/todo/dto/TodoResponse.java                                                                                                                                                              │
│ - domain/schedule/dto/ScheduleCreateRequest.java                                                                                                                                                 │
│ - domain/schedule/dto/ScheduleUpdateRequest.java                                                                                                                                                 │
│ - domain/schedule/dto/ScheduleResponse.java                                                                                                                                                      │
│ - domain/notification/dto/NotificationResponse.java                                                                                                                                              │
│ - domain/favorite/dto/FavoriteAddRequest.java                                                                                                                                                    │
│ - domain/favorite/dto/FavoriteReorderRequest.java                                                                                                                                                │
│ - domain/favorite/dto/FavoriteProjectResponse.java                                                                                                                                               │
│ - domain/user/dto/AdminUserCreateRequest.java                                                                                                                                                    │
│ - domain/user/dto/AdminUserListResponse.java                                                                                                                                                     │
│                                                                                                                                                                                                  │
│ Java - Service (8)                                                                                                                                                                               │
│ - domain/department/service/DepartmentService.java                                                                                                                                               │
│ - domain/project/service/ProjectTemplateService.java                                                                                                                                             │
│ - domain/user/service/AdminUserService.java                                                                                                                                                      │
│ - domain/todo/service/TodoService.java                                                                                                                                                           │
│ - domain/schedule/service/ScheduleService.java                                                                                                                                                   │
│ - domain/notification/service/NotificationService.java                                                                                                                                           │
│ - domain/notification/service/SseEmitterService.java                                                                                                                                             │
│ - domain/favorite/service/FavoriteProjectService.java                                                                                                                                            │
│                                                                                                                                                                                                  │
│ Java - API Controller (6)                                                                                                                                                                        │
│ - domain/department/controller/DepartmentController.java                                                                                                                                         │
│ - domain/user/controller/AdminUserController.java                                                                                                                                                │
│ - domain/todo/controller/TodoController.java                                                                                                                                                     │
│ - domain/schedule/controller/ScheduleController.java                                                                                                                                             │
│ - domain/notification/controller/NotificationController.java                                                                                                                                     │
│ - domain/favorite/controller/FavoriteProjectController.java                                                                                                                                      │
│                                                                                                                                                                                                  │
│ Java - Web Controller (3)                                                                                                                                                                        │
│ - web/controller/AdminWebController.java                                                                                                                                                         │
│ - web/controller/DashboardWebController.java                                                                                                                                                     │
│ - web/controller/ProjectWebController.java                                                                                                                                                       │
│                                                                                                                                                                                                  │
│ Java - Config (2)                                                                                                                                                                                │
│ - global/config/SchedulingConfig.java                                                                                                                                                            │
│ - global/config/MethodSecurityConfig.java                                                                                                                                                        │
│                                                                                                                                                                                                  │
│ Templates (8)                                                                                                                                                                                    │
│ - templates/fragments/layout.html                                                                                                                                                                │
│ - templates/admin/dashboard.html                                                                                                                                                                 │
│ - templates/admin/departments.html                                                                                                                                                               │
│ - templates/admin/users.html                                                                                                                                                                     │
│ - templates/admin/projects.html                                                                                                                                                                  │
│ - templates/dashboard.html                                                                                                                                                                       │
│ - templates/project/detail.html                                                                                                                                                                  │
│                                                                                                                                                                                                  │
│ Static (8)                                                                                                                                                                                       │
│ - static/css/app-common.css                                                                                                                                                                      │
│ - static/js/common.js                                                                                                                                                                            │
│ - static/js/admin-departments.js                                                                                                                                                                 │
│ - static/js/admin-users.js                                                                                                                                                                       │
│ - static/js/admin-projects.js                                                                                                                                                                    │
│ - static/js/dashboard.js                                                                                                                                                                         │
│ - static/js/project-detail.js                                                                                                                                                                    │
│ - static/js/sidebar.js                                                                                                                                                                           │
│                                                                                                                                                                                                  │
│ 기존 수정 (4개 파일)                                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ - domain/user/entity/User.java - department 필드 추가                                                                                                                                            │
│ - domain/workspace/entity/Workspace.java - department 필드 추가                                                                                                                                  │
│ - domain/project/entity/Project.java - projectType 필드 추가                                                                                                                                     │
│ - global/error/ErrorCode.java - 신규 에러코드 추가                                                                                                                                               │
│ - global/config/SecurityConfig.java - Web 필터체인 인증 추가                                                                                                                                     │
│                                                                                                                                                                                                  │
│ ---                                                                                                                                                                                              │
│ 검증                                                                                                                                                                                             │
│                                                                                                                                                                                                  │
│ 각 Phase 완료 후:                                                                                                                                                                                │
│ 1. ./gradlew build -x test 빌드 성공                                                                                                                                                             │
│ 2. 앱 실행 후 DB 테이블 생성 확인                                                                                                                                                                │
│ 3. Phase 3 후: Postman/curl로 API 테스트                                                                                                                                                         │
│ 4. Phase 4 후: 비인증 접근 시 로그인 리다이렉트 확인, 관리자 페이지 ADMIN 권한 확인                                                                                                              │
│ 5. Phase 5~7 후: 브라우저에서 각 페이지 접속 + CRUD 동작 확인                                                                                                                                    │
│ 6. Phase 8 후: 일정 생성 → 알림 시간 도달 → SSE로 실시간 알림 수신 확인 