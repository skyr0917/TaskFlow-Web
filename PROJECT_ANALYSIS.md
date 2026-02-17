# TaskFlow-Web 프로젝트 상세 분석 문서

> **분석일**: 2026-02-16 (최종 업데이트)
> **기술 스택**: Spring Boot 3.5.10 + Thymeleaf + Spring Security + JPA (Java 21, Gradle 8.14.4)
> **패키지**: `kr.co.taskflowweb`

---

## 목차

1. [프로젝트 개요](#1-프로젝트-개요)
2. [보안 아키텍처](#2-보안-아키텍처)
3. [SSR 웹 페이지 (URL별 상세)](#3-ssr-웹-페이지)
4. [REST API 엔드포인트 (URL별 상세)](#4-rest-api-엔드포인트)
5. [공통 컴포넌트](#5-공통-컴포넌트)
6. [프론트엔드 JavaScript 상세](#6-프론트엔드-javascript-상세)
7. [네비게이션 플로우](#7-네비게이션-플로우)
8. [기능별 동작 플로우 상세](#8-기능별-동작-플로우-상세)
9. [엔드포인트 요약 통계](#9-엔드포인트-요약-통계)

---

## 1. 프로젝트 개요

TaskFlow-Web은 **업무 관리 플랫폼**으로, 워크스페이스 기반의 프로젝트 관리, TODO 칸반보드, 일정 관리, 실시간 알림 등을 제공합니다.

### 핵심 도메인

| 도메인 | 설명 |
|--------|------|
| **Auth** | JWT + 세션 하이브리드 인증 |
| **User** | 사용자 프로필 관리, 비밀번호 변경 |
| **Department** | 부서 관리 (생성 시 워크스페이스+보고 프로젝트 자동 생성) |
| **Workspace** | 프로젝트를 그룹화하는 워크스페이스 |
| **Project** | TODO/SCHEDULE/GENERAL/REPORT 타입 프로젝트 |
| **Todo** | 칸반보드 기반 할일 관리 (CRUD + 상태변경 + 드래그앤드롭) |
| **Schedule** | 일정 관리 (CRUD + 알림 지원) |
| **Notification** | DB + SSE 실시간 알림 (드롭다운 패널 UI) |
| **Favorite** | 즐겨찾기 프로젝트 (사이드바 연동) |

---

## 2. 보안 아키텍처

### 듀얼 필터 체인

```
┌───────────────────────────────────────────────────────────────┐
│                      SecurityConfig                           │
├──────────────────────────┬────────────────────────────────────┤
│   API Filter Chain       │      Web Filter Chain              │
│   (Order 1)              │      (Order 2)                     │
│                          │                                    │
│   매칭: /api/** 중       │      매칭: /**                     │
│   SSE stream 경로 제외   │      (SSE stream 포함)             │
│                          │                                    │
│   Session: STATELESS     │      Session: STATEFUL             │
│   Auth: JWT Bearer Token │      Auth: Form Login (Session)    │
│   EntryPoint: 401 JSON   │      Login: /auth/login            │
│                          │      Process: /auth/session-login  │
└──────────────────────────┴────────────────────────────────────┘
```

### SSE 인증 처리

```java
// API 필터 체인의 securityMatcher (람다)
.securityMatcher(request -> {
    String path = request.getRequestURI();
    // SSE 스트림은 API 체인에서 제외 → 웹 체인(세션 인증)으로 처리
    if ("/api/v1/notifications/stream".equals(path)) return false;
    return path.startsWith("/api/");
})
```

**설계 이유**: 브라우저의 `EventSource` API는 HTTP 헤더를 커스텀할 수 없어 JWT Bearer 토큰을 보낼 수 없음. 따라서 SSE 엔드포인트를 API 체인(JWT/Stateless)에서 제외하고, 웹 체인(세션 기반)에서 처리하여 세션 쿠키로 인증.

### 접근 권한 매트릭스

| 경로 패턴 | 접근 권한 | 필터 체인 |
|-----------|-----------|-----------|
| `/api/v1/auth/**` | 공개 (permitAll) | API (JWT) |
| `/api/v1/admin/**` | ADMIN 역할 필수 | API (JWT) |
| `/api/v1/notifications/stream` | 인증된 사용자 | **Web (Session)** |
| `/api/v1/**` (그 외) | 인증된 사용자 | API (JWT) |
| `/auth/**` | 공개 (permitAll) | Web (Session) |
| `/admin/**` | ADMIN 역할 필수 | Web (Session) |
| `/css/**, /js/**, /images/**` | 공개 (정적 리소스) | Web (Session) |
| `/**` | 인증된 사용자 | Web (Session) |

### 인증 플로우

```
[로그인 페이지]
    │
    ├─ 1. POST /api/v1/auth/login → JWT(Access+Refresh) 발급 → localStorage 저장
    │
    └─ 2. Hidden Form POST /auth/session-login → Spring Security 세션 생성
         │
         └─ 결과: JWT(API 호출용) + Session(페이지 접근/SSE용) 동시 보유
```

---

## 3. SSR 웹 페이지

### 3.1 인증 페이지

#### `GET /auth/login` — 로그인 페이지

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `AuthPageController.login()` |
| **템플릿** | `templates/auth/login.html` |
| **접근 권한** | 공개 |

**기능 상세:**
- 이메일/비밀번호 입력 폼
- 하이브리드 인증 처리:
  1. `/api/v1/auth/login` API 호출 → JWT 토큰 획득 → localStorage 저장
  2. Hidden form을 `/auth/session-login`으로 제출 → Spring Security 세션 생성
- 인증 실패 시 에러 메시지 표시
- 회원가입 페이지 링크 제공

---

#### `GET /auth/signup` — 회원가입 페이지

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `AuthPageController.signup()` |
| **템플릿** | `templates/auth/signup.html` |
| **접근 권한** | 공개 |

**기능 상세:**
- 이름, 이메일, 비밀번호(8자 이상) 입력 폼
- `/api/v1/auth/signup` API 호출로 회원가입 처리
- 성공 시 1.5초 후 로그인 페이지로 리다이렉트
- 유효성 검증 실패 시 에러 메시지 표시

---

### 3.2 사용자 대시보드

#### `GET /dashboard` (+ `GET /` 리다이렉트) — 메인 대시보드

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `DashboardWebController.dashboard()` |
| **템플릿** | `templates/dashboard.html` |
| **JavaScript** | `static/js/dashboard.js` |
| **접근 권한** | 인증된 사용자 |

**서버 사이드 데이터 로딩 (컨트롤러):**

| 모델 변수 | 소스 | 설명 |
|-----------|------|------|
| `currentUser` | `@AuthenticationPrincipal` | 현재 사용자 정보 |
| `currentPage` | 하드코딩 `"dashboard"` | 사이드바 활성 메뉴 |
| `projects` | `ProjectMemberRepository` → `ProjectResponse` | 사용자 참여 프로젝트 목록 (DELETED 제외) |
| `favorites` | `FavoriteProjectService` | 즐겨찾기 목록 |
| `favoriteProjectIds` | `favorites` 스트림 | 즐겨찾기 프로젝트 ID 리스트 |
| `todaySchedules` | `ScheduleService.getByDateRange()` | 오늘의 일정 (00:00~23:59) |

**UI 구성:**

| 섹션 | 기능 |
|------|------|
| **오늘의 일정** | 오늘 날짜의 일정을 시간/설명과 함께 표시 |
| **내 프로젝트 그리드** | 참여 중인 모든 프로젝트를 카드 형태로 표시 |
| **프로젝트 카드** | 이름, 설명, 타입 뱃지, 상태 뱃지, 즐겨찾기 별 토글 |
| **즐겨찾기 관리** | 별 아이콘 클릭으로 즐겨찾기 추가/제거 → 사이드바 업데이트 |
| **빈 상태** | 프로젝트가 없을 때 안내 메시지 표시 |

**사용자 인터랙션:**
- 프로젝트 카드 클릭 → `/projects/{id}`로 이동
- 별 아이콘 클릭 → 즐겨찾기 토글 (API 호출)

---

### 3.3 프로젝트 상세 페이지

#### `GET /projects/{id}` — 프로젝트 상세

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `ProjectWebController.projectDetail()` |
| **템플릿** | `templates/project/detail.html` |
| **JavaScript** | `static/js/project-detail.js` |
| **접근 권한** | 인증된 사용자 |

**서버 사이드 데이터 로딩 (컨트롤러):**

| 모델 변수 | 소스 | 설명 |
|-----------|------|------|
| `currentUser` | `@AuthenticationPrincipal` | 현재 사용자 |
| `currentPage` | 하드코딩 `"project-detail"` | 사이드바 활성 메뉴 |
| `project` | `ProjectRepository` | Project 엔티티 (DELETED 제외) |
| `projectType` | `project.getProjectType().name()` | 프로젝트 타입 문자열 |
| `isFavorite` | `FavoriteRepository` | 즐겨찾기 여부 |
| `todos` | `TodoService.getByProject()` | (TODO 타입만) TODO 목록 |
| `schedules` | `ScheduleService.getByUser()` | (SCHEDULE 타입만) 일정 목록 |

**Thymeleaf → JS 인라인 변수:**

```javascript
const PROJECT_ID = /*[[${project.id}]]*/ 0;
const PROJECT_TYPE = /*[[${projectType}]]*/ 'GENERAL';
const PROJECT_NAME = /*[[${project.name}]]*/ '';
const PROJECT_DESC = /*[[${project.description}]]*/ '';
```

**공통 헤더:**

```
┌─────────────────────────────────────────────────────────┐
│ [프로젝트명] [타입뱃지] [★ 즐겨찾기]    [⚙ 설정] [🔔 알림] │
└─────────────────────────────────────────────────────────┘
```

- 프로젝트 이름 + 타입 뱃지 (badge-info)
- 즐겨찾기 별 토글 (★ filled / ☆ empty)
- 설정 기어 아이콘 → 프로젝트 설정 모달 (`openProjectSettings()`)
- 알림 벨 아이콘 → 알림 드롭다운 패널 (`toggleNotificationPanel()`)
- 프로젝트 설명 카드 (있을 경우)

**프로젝트 타입별 UI:**

##### TODO 프로젝트 (`projectType == 'TODO'`)

```
┌──── [+ Add TODO] ─────────────────────────────────────────┐
│                                                            │
│ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐      │
│ │Completed │ │In Progress│ │ Waiting  │ │ On Hold  │      │
│ │ (green)  │ │  (blue)  │ │ (yellow) │ │  (red)   │      │
│ ├──────────┤ ├──────────┤ ├──────────┤ ├──────────┤      │
│ │ [카드]   │ │ [카드]   │ │ [카드]   │ │ [카드]   │      │
│ │ ✎ ✖    │ │ ✎ ✖    │ │          │ │          │      │
│ │ [카드]   │ │          │ │          │ │          │      │
│ │ ✎ ✖    │ │          │ │          │ │          │      │
│ └──────────┘ └──────────┘ └──────────┘ └──────────┘      │
│          ←── 드래그 앤 드롭으로 상태 변경 ──→               │
└────────────────────────────────────────────────────────────┘
```

| 기능 | 설명 | 트리거 |
|------|------|--------|
| 칸반 보드 | 4개 컬럼: COMPLETED, IN_PROGRESS, WAITING, ON_HOLD | 페이지 로드 시 `loadTodos()` |
| 드래그 앤 드롭 | 카드를 컬럼 간 이동 → `PATCH /status` | `dropTodo(event, newStatus)` |
| TODO 추가 | 모달에서 제목/설명 입력 | `openAddTodoModal()` → `saveTodo()` (POST) |
| TODO 수정 | 카드 ✎ 버튼 → 모달에 기존 데이터 로드 | `editTodo(id)` → `saveTodo()` (PUT) |
| TODO 삭제 | 카드 ✖ 버튼 → 확인 다이얼로그 | `deleteTodo(id)` |
| 카드 카운트 | 각 컬럼 헤더의 실시간 아이템 수 | `loadTodos()`에서 자동 계산 |

**TODO 모달 (Add/Edit 겸용):**

| 요소 | ID | 역할 |
|------|-----|------|
| Hidden ID | `todoId` | 편집 시 기존 TODO ID 저장 (빈값이면 신규) |
| 제목 | `todoTitle` | 필수 입력 |
| 설명 | `todoDesc` | 선택 입력 (textarea) |
| 모달 타이틀 | `todoModalTitle` | "Add TODO" 또는 "Edit TODO" |
| 저장 버튼 | - | `saveTodo()` — id 유무에 따라 POST/PUT 분기 |

---

##### SCHEDULE 프로젝트 (`projectType == 'SCHEDULE'`)

| 기능 | 설명 | 트리거 |
|------|------|--------|
| 일정 목록 | JS로 동적 로드, 시간/제목/설명 표시 | 페이지 로드 시 `loadSchedules()` |
| 일정 추가 | 모달에서 제목/설명/시간/종일/알림 입력 | `openAddScheduleModal()` → `saveSchedule()` (POST) |
| 일정 수정 | Edit 버튼 → 모달에 기존 데이터 로드 | `editSchedule(id)` → `saveSchedule()` (PUT) |
| 일정 삭제 | Delete 버튼 → 확인 다이얼로그 | `deleteSchedule(id)` |

**일정 로드 방식**: `GET /api/v1/schedules` 전체 조회 → 클라이언트에서 `projectId === PROJECT_ID` 필터링

**Schedule 모달 (Add/Edit 겸용):**

| 요소 | ID | 역할 |
|------|-----|------|
| Hidden ID | `scheduleId` | 편집 시 기존 일정 ID |
| 제목 | `schedTitle` | 필수 입력 |
| 설명 | `schedDesc` | 선택 입력 |
| 시작 시간 | `schedStart` | `datetime-local`, 필수 |
| 종료 시간 | `schedEnd` | `datetime-local`, 필수 |
| 종일 여부 | `schedAllDay` | 체크박스 |
| 알림 설정 | `schedNotify` | 드롭다운 (없음/5/10/15/30/60분) |
| 모달 타이틀 | `scheduleModalTitle` | "Add Schedule" 또는 "Edit Schedule" |

---

##### GENERAL / REPORT 프로젝트

| 기능 | 설명 | 트리거 |
|------|------|--------|
| 프로젝트 정보 | 타입 뱃지, 상태, 생성일시 표시 | SSR (Thymeleaf) |
| 멤버 목록 | 아바타(이니셜) + 이름 + 이메일 + 역할 뱃지 | 페이지 로드 시 `loadProjectMembers()` |

**멤버 목록 데이터**: `GET /api/v1/projects/{id}/members` → 각 멤버별 userName, userEmail, role 표시

---

##### 프로젝트 설정 모달 (전 타입 공통)

```
┌─────────────────────────────────┐
│  Project Settings         [✕]  │
├─────────────────────────────────┤
│  Project Name: [__________]    │
│  Description:  [__________]    │
│                [__________]    │
├─────────────────────────────────┤
│ [🗑 Delete Project]    [Cancel] [Save] │
└─────────────────────────────────┘
```

| 기능 | 설명 | 트리거 |
|------|------|--------|
| 이름/설명 수정 | PUT `/api/v1/projects/{id}` | `saveProjectSettings()` → 페이지 리로드 |
| 프로젝트 삭제 | 확인 다이얼로그 → DELETE → 대시보드 리다이렉트 | `deleteProject()` |

---

### 3.4 사용자 설정 페이지

#### `GET /settings` — 프로필/비밀번호 설정

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `DashboardWebController.settings()` |
| **템플릿** | `templates/settings.html` |
| **JavaScript** | `static/js/settings.js` |
| **접근 권한** | 인증된 사용자 |

**서버 사이드 데이터 로딩:**

| 모델 변수 | 설명 |
|-----------|------|
| `currentUser` | 현재 사용자 (사이드바 표시용) |
| `currentPage` | `"settings"` (사이드바 활성 메뉴) |

**UI 구성 (settings-grid: 2열 그리드):**

```
┌─────────────────────────┐  ┌─────────────────────────┐
│       Profile           │  │     Account Info        │
├─────────────────────────┤  ├─────────────────────────┤
│ Name:     [__________]  │  │ Email:   user@test.com  │
│ Image URL:[__________]  │  │ Role:    USER           │
│ Theme:                  │  │ Theme:   aurora         │
│  [Aurora] [Frost]       │  │ Joined:  2026-01-15     │
│                         │  │                         │
│ [Save Profile]          │  │                         │
└─────────────────────────┘  └─────────────────────────┘
┌─────────────────────────┐
│    Change Password      │
├─────────────────────────┤
│ Current: [__________]   │
│ New:     [__________]   │
│ Confirm: [__________]   │
│                         │
│ [Change Password]       │
└─────────────────────────┘
```

| 기능 | 설명 | API |
|------|------|-----|
| 프로필 로드 | 이름, 이미지URL, 테마 폼 채우기 + 계정 정보 표시 | `GET /api/v1/users/me` |
| 프로필 수정 | 이름, 프로필 이미지 URL, 테마 변경 | `PUT /api/v1/users/me` |
| 테마 전환 | Aurora / Frost 버튼 토글 (선택 시 `.selected` 클래스) | 프로필 저장 시 함께 전송 |
| 비밀번호 변경 | 현재 비밀번호 확인 → 새 비밀번호(8자+) 설정 | `PATCH /api/v1/users/me/password` |

**비밀번호 변경 유효성 검증 (클라이언트):**
1. 세 필드 모두 입력 필수
2. 새 비밀번호 8자 이상
3. 새 비밀번호 == 확인 비밀번호 일치 검사

**비밀번호 변경 유효성 검증 (서버):**
1. `@NotBlank` — 현재/새 비밀번호 필수
2. `@Size(min = 8)` — 새 비밀번호 최소 8자
3. `PasswordEncoder.matches()` — 현재 비밀번호 BCrypt 검증 (실패 시 `INVALID_PASSWORD`)

---

### 3.5 관리자 페이지

#### `GET /admin/dashboard` — 관리자 대시보드

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `AdminWebController.dashboard()` |
| **템플릿** | `templates/admin/dashboard.html` |
| **접근 권한** | ADMIN 역할 필수 |

**기능 상세:**

| 통계 카드 | 설명 |
|-----------|------|
| 전체 사용자 수 | DB의 총 사용자 카운트 |
| 전체 부서 수 | 삭제되지 않은 부서 카운트 |
| 전체 프로젝트 수 | 삭제되지 않은 프로젝트 카운트 |
| 활성 사용자 수 | UserStatus.ACTIVE 상태의 사용자 |

**퀵 액션:**
- 부서 관리 바로가기 → `/admin/departments`
- 사용자 관리 바로가기 → `/admin/users`
- 프로젝트 관리 바로가기 → `/admin/projects`

---

#### `GET /admin/departments` — 부서 관리

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `AdminWebController.departments()` |
| **템플릿** | `templates/admin/departments.html` |
| **JavaScript** | `static/js/admin-departments.js` |
| **접근 권한** | ADMIN 역할 필수 |

**기능 상세:**

| 기능 | 설명 |
|------|------|
| 부서 테이블 | 색상 도트, 이름, 생성일, 액션 버튼 |
| 부서 추가 모달 | 이름 + 8가지 프리셋 컬러 피커 |
| 부서 수정 | 기존 데이터 로드 후 모달에서 수정 |
| 부서 삭제 | 확인 다이얼로그 후 소프트 삭제 |
| **자동 생성** | 부서 생성 시 워크스페이스 + 일간/주간/월간 보고 프로젝트 자동 생성 (백엔드) |

---

#### `GET /admin/users` — 사용자 관리

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `AdminWebController.users()` |
| **템플릿** | `templates/admin/users.html` |
| **JavaScript** | `static/js/admin-users.js` |
| **접근 권한** | ADMIN 역할 필수 |

**기능 상세:**

| 기능 | 설명 | 트리거 |
|------|------|--------|
| 사용자 테이블 | 이름, 이메일, 부서, 역할 뱃지, 상태 뱃지, 생성일 | `loadUsers()` |
| 사용자 추가 | 모달에서 이름/이메일/비밀번호(8자+)/부서/역할 입력 | `openAddUserModal()` → `saveUser()` (POST) |
| 사용자 수정 | Edit 버튼 → 모달에 기존 데이터 로드 (비밀번호 선택적) | `editUser(id)` → `saveUser()` (PUT) |
| 프로젝트 조회 | 해당 사용자의 소속 프로젝트 목록을 2차 모달로 표시 | `viewUserProjects(userId)` |
| 사용자 비활성화 | 확인 후 UserStatus → INACTIVE | `deactivateUser(id)` |

**사용자 모달 (Add/Edit 겸용):**

| 요소 | ID | 역할 |
|------|-----|------|
| Hidden ID | `userId` | 편집 시 기존 사용자 ID |
| 이름 | `userName` | 필수 |
| 이메일 | `userEmail` | 필수 |
| 비밀번호 | `userPassword` | 신규 시 필수(8자+), 수정 시 선택적 |
| 부서 | `userDepartment` | SSR 드롭다운 (부서명으로 매칭) |
| 역할 | `userRole` | USER / ADMIN |
| 모달 타이틀 | `userModalTitle` | "Add User" 또는 "Edit User" |

**수정 시 부서 매칭 로직**: API 응답의 `departmentName`과 드롭다운 옵션의 `text`를 비교하여 선택

---

#### `GET /admin/projects` — 프로젝트 관리

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `AdminWebController.projects()` |
| **템플릿** | `templates/admin/projects.html` |
| **JavaScript** | `static/js/admin-projects.js` |
| **접근 권한** | ADMIN 역할 필수 |

**기능 상세:**

| 기능 | 설명 |
|------|------|
| 프로젝트 테이블 | 전체 워크스페이스의 프로젝트 통합 조회 |
| 테이블 컬럼 | 이름, 타입 뱃지(색상 코딩), 상태 뱃지, 워크스페이스명, 생성일 |
| 프로젝트 삭제 | 확인 다이얼로그 후 소프트 삭제 |

---

### 3.6 개발/샘플 페이지

#### `GET /sample/showcase` — 디자인 시스템 쇼케이스

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `SampleController.showcase()` |
| **템플릿** | `templates/sample/sample-showcase.html` |
| **역할** | Glassmorphism 테마 디자인 시스템 데모 |

- 테마 전환: Aurora / Frost
- 샘플 사이드바, 통계 카드, 주간 차트, 테이블, 프로그레스 바, 액티비티 피드
- 테마 변경 시 `/api/v1/users/me` PUT으로 DB 저장

---

#### `GET /board/write` — 리치 텍스트 에디터 데모

| 항목 | 내용 |
|------|------|
| **컨트롤러** | `BoardController.write()` |
| **템플릿** | `templates/board/write.html` |
| **역할** | TOAST UI WYSIWYG 에디터 데모 |

---

## 4. REST API 엔드포인트

### 4.1 인증 API (`/api/v1/auth`)

#### `POST /api/v1/auth/signup` — 회원가입

| 항목 | 내용 |
|------|------|
| **메서드** | `AuthController.signup()` |
| **접근 권한** | 공개 (permitAll) |
| **응답** | `ApiResponse<UserResponse>` |

**Request Body — `SignupRequest`:**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `email` | String | O | 유효한 이메일 형식 |
| `password` | String | O | 8~100자 |
| `name` | String | O | 최대 50자 |

**비즈니스 로직:**
- USER 역할로 새 사용자 계정 생성
- 개인 워크스페이스 + Schedule/TODO 프로젝트 자동 생성
- 응답 메시지: "회원가입이 완료되었습니다."

---

#### `POST /api/v1/auth/login` — 로그인

| 항목 | 내용 |
|------|------|
| **메서드** | `AuthController.login()` |
| **접근 권한** | 공개 (permitAll) |
| **응답** | `ApiResponse<TokenResponse>` |

**Request Body — `LoginRequest`:**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `email` | String | O | 유효한 이메일 |
| `password` | String | O | 비밀번호 |

**Response — `TokenResponse`:**

| 필드 | 설명 |
|------|------|
| `accessToken` | JWT 액세스 토큰 (30분 유효) |
| `refreshToken` | JWT 리프레시 토큰 (14일 유효, DB 저장) |
| `tokenType` | "Bearer" |

---

#### `POST /api/v1/auth/refresh` — 토큰 갱신

| 항목 | 내용 |
|------|------|
| **메서드** | `AuthController.refresh()` |
| **접근 권한** | 공개 (permitAll) |
| **Request Body** | `TokenRefreshRequest` (refreshToken) |
| **응답** | `ApiResponse<TokenResponse>` |

**비즈니스 로직:** DB에서 리프레시 토큰 검증 → 새 토큰 쌍 발급 → DB 업데이트

---

#### `POST /api/v1/auth/logout` — 로그아웃

| 항목 | 내용 |
|------|------|
| **메서드** | `AuthController.logout()` |
| **접근 권한** | 공개 (permitAll) |
| **Request Body** | `TokenRefreshRequest` (refreshToken) |
| **응답** | `ApiResponse<Void>` |

**비즈니스 로직:** DB에서 리프레시 토큰 하드 삭제

---

### 4.2 사용자 API (`/api/v1/users`)

#### `GET /api/v1/users/me` — 내 프로필 조회

| 항목 | 내용 |
|------|------|
| **메서드** | `UserController.getMyProfile()` |
| **접근 권한** | 인증된 사용자 (JWT) |
| **응답** | `ApiResponse<UserResponse>` |

**Response — `UserResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 사용자 ID |
| `email` | String | 이메일 |
| `name` | String | 이름 |
| `profileImage` | String | 프로필 이미지 URL |
| `status` | String | ACTIVE/INACTIVE |
| `role` | String | USER/ADMIN |
| `theme` | String | 테마 (기본: "aurora") |
| `createdAt` | LocalDateTime | 생성일시 |

---

#### `PUT /api/v1/users/me` — 내 프로필 수정

| 항목 | 내용 |
|------|------|
| **메서드** | `UserController.updateMyProfile()` |
| **접근 권한** | 인증된 사용자 (JWT) |
| **응답** | `ApiResponse<UserResponse>` |

**Request Body — `UserUpdateRequest`:**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `name` | String | X | 최대 50자 (null이면 변경 안 함) |
| `profileImage` | String | X | 프로필 이미지 URL (null이면 변경 안 함) |
| `theme` | String | X | 테마 이름 (null이면 변경 안 함) |

**비즈니스 로직:** `User.updateProfile(name, profileImage, theme)` — null이 아닌 필드만 갱신

---

#### `PATCH /api/v1/users/me/password` — 비밀번호 변경

| 항목 | 내용 |
|------|------|
| **메서드** | `UserController.changePassword()` |
| **접근 권한** | 인증된 사용자 (JWT) |
| **응답** | `ApiResponse<Void>` |

**Request Body — `PasswordChangeRequest`:**

| 필드 | 타입 | 필수 | 검증 | 설명 |
|------|------|------|------|------|
| `currentPassword` | String | O | `@NotBlank` | 현재 비밀번호 |
| `newPassword` | String | O | `@NotBlank`, `@Size(min=8)` | 새 비밀번호 |

**비즈니스 로직 (`UserService.changePassword()`):**
1. 이메일로 사용자 조회 (없으면 `USER_NOT_FOUND`)
2. `PasswordEncoder.matches(currentPassword, user.getPassword())` (불일치 시 `INVALID_PASSWORD`)
3. `user.changePassword(passwordEncoder.encode(newPassword))`

---

### 4.3 관리자 사용자 API (`/api/v1/admin/users`)

#### `POST /api/v1/admin/users` — 사용자 생성

| 항목 | 내용 |
|------|------|
| **메서드** | `AdminUserController.create()` |
| **접근 권한** | ADMIN 역할 필수 |
| **응답** | `ApiResponse<AdminUserListResponse>` |

**Request Body — `AdminUserCreateRequest`:**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `email` | String | O | 유효한 이메일 |
| `password` | String | O | 8~100자 |
| `name` | String | O | 최대 50자 |
| `departmentId` | Long | X | 부서 ID |
| `role` | UserRole | X | USER/ADMIN |

**비즈니스 로직:**
- 사용자 생성 + 부서 배정
- 개인 워크스페이스 + TODO/Schedule 프로젝트 자동 생성
- 부서 워크스페이스에 멤버 추가

---

#### `GET /api/v1/admin/users` — 전체 사용자 목록

| 항목 | 내용 |
|------|------|
| **메서드** | `AdminUserController.getAll()` |
| **접근 권한** | ADMIN 역할 필수 |
| **응답** | `ApiResponse<List<AdminUserListResponse>>` |

**Response — `AdminUserListResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 사용자 ID |
| `email` | String | 이메일 |
| `name` | String | 이름 |
| `departmentName` | String | 부서명 (null 가능) |
| `role` | String | 역할 |
| `status` | String | 상태 |
| `createdAt` | LocalDateTime | 생성일시 |

---

#### `PUT /api/v1/admin/users/{id}` — 사용자 수정

| 항목 | 내용 |
|------|------|
| **메서드** | `AdminUserController.update()` |
| **접근 권한** | ADMIN 역할 필수 |
| **Path Variable** | `id` (Long) — 사용자 ID |
| **Request Body** | `AdminUserCreateRequest` (동일) |
| **응답** | `ApiResponse<AdminUserListResponse>` |

**비즈니스 로직:** `user.updateProfile(name)` + `user.updateDepartment(department)`

---

#### `DELETE /api/v1/admin/users/{id}` — 사용자 비활성화

| 항목 | 내용 |
|------|------|
| **메서드** | `AdminUserController.deactivate()` |
| **접근 권한** | ADMIN 역할 필수 |
| **응답** | `ApiResponse<Void>` |

**비즈니스 로직:** 소프트 삭제 (UserStatus → INACTIVE)

---

#### `GET /api/v1/admin/users/{id}/projects` — 사용자 프로젝트 조회

| 항목 | 내용 |
|------|------|
| **메서드** | `AdminUserController.getUserProjects()` |
| **접근 권한** | ADMIN 역할 필수 |
| **응답** | `ApiResponse<List<ProjectResponse>>` |

---

### 4.4 워크스페이스 API (`/api/v1/workspaces`)

#### `POST /api/v1/workspaces` — 워크스페이스 생성

| 항목 | 내용 |
|------|------|
| **메서드** | `WorkspaceController.create()` |
| **접근 권한** | 인증된 사용자 |
| **Request Body** | `WorkspaceCreateRequest` (name, description) |
| **응답** | `ApiResponse<WorkspaceResponse>` |

**비즈니스 로직:** 워크스페이스 생성 + 현재 사용자를 OWNER로 멤버 추가

---

#### `GET /api/v1/workspaces` — 내 워크스페이스 목록

| 항목 | 내용 |
|------|------|
| **메서드** | `WorkspaceController.getMyWorkspaces()` |
| **접근 권한** | 인증된 사용자 |
| **응답** | `ApiResponse<List<WorkspaceResponse>>` |

**Response — `WorkspaceResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 워크스페이스 ID |
| `name` | String | 이름 |
| `description` | String | 설명 |
| `ownerId` | Long | 소유자 ID |
| `ownerName` | String | 소유자 이름 |
| `createdAt` | LocalDateTime | 생성일시 |

---

#### `GET /api/v1/workspaces/{id}` — 상세 조회
#### `PUT /api/v1/workspaces/{id}` — 수정 (OWNER)
#### `DELETE /api/v1/workspaces/{id}` — 삭제 (OWNER, 소프트 삭제)

---

### 4.5 워크스페이스 멤버 API (`/api/v1/workspaces/{workspaceId}/members`)

| 메서드 | 경로 | 권한 | 설명 |
|--------|------|------|------|
| POST | `.../members` | OWNER/MANAGER | 이메일로 멤버 초대 (role 지정) |
| GET | `.../members` | 인증된 사용자 | 멤버 목록 (id, userId, userName, userEmail, role) |
| PUT | `.../members/{memberId}` | OWNER/MANAGER | 멤버 역할 변경 |
| DELETE | `.../members/{memberId}` | OWNER/MANAGER | 멤버 제거 |

---

### 4.6 프로젝트 API

| 메서드 | 경로 | 권한 | 설명 |
|--------|------|------|------|
| POST | `/api/v1/workspaces/{wid}/projects` | 워크스페이스 멤버 | 프로젝트 생성 (생성자 OWNER 자동 추가) |
| GET | `/api/v1/workspaces/{wid}/projects` | 인증된 사용자 | 워크스페이스별 프로젝트 목록 |
| GET | `/api/v1/projects/{id}` | 인증된 사용자 | 프로젝트 상세 조회 |
| PUT | `/api/v1/projects/{id}` | LEADER/OWNER | 프로젝트 수정 (name, description) |
| DELETE | `/api/v1/projects/{id}` | LEADER/OWNER | 프로젝트 소프트 삭제 |

**Response — `ProjectResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 프로젝트 ID |
| `name` | String | 이름 |
| `description` | String | 설명 |
| `status` | ProjectStatus | 상태 |
| `projectType` | ProjectType | 타입 |
| `workspaceId` | Long | 워크스페이스 ID |
| `createdAt` | LocalDateTime | 생성일시 |

---

### 4.7 프로젝트 멤버 API (`/api/v1/projects/{projectId}/members`)

| 메서드 | 경로 | 권한 | 설명 |
|--------|------|------|------|
| POST | `.../members` | LEADER | 이메일로 멤버 추가 (role 지정) |
| GET | `.../members` | 인증된 사용자 | 멤버 목록 (userName, userEmail, role 등) |
| DELETE | `.../members/{memberId}` | LEADER | 멤버 제거 |

---

### 4.8 TODO API (`/api/v1/todos`)

#### `POST /api/v1/todos` — TODO 생성

**Request Body — `TodoCreateRequest`:**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `projectId` | Long | O | 프로젝트 ID |
| `title` | String | O | 최대 200자 |
| `description` | String | X | 최대 1000자 |

**Response — `TodoResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | TODO ID |
| `title` | String | 제목 |
| `description` | String | 설명 |
| `status` | TodoStatus | COMPLETED/IN_PROGRESS/WAITING/ON_HOLD |
| `sortOrder` | Integer | 정렬 순서 |
| `projectId` | Long | 프로젝트 ID |
| `createdAt` | LocalDateTime | 생성일시 |

---

#### `GET /api/v1/todos?projectId={projectId}` — 프로젝트별 TODO 목록

| 항목 | 내용 |
|------|------|
| **Query Param** | `projectId` (Long, 필수) |
| **프론트 사용** | `loadTodos()` — 칸반 보드 컬럼별로 분배 |

---

#### `PUT /api/v1/todos/{id}` — TODO 수정

| 항목 | 내용 |
|------|------|
| **Request Body** | `TodoUpdateRequest` (title, description) |
| **프론트 사용** | `saveTodo()` — todoId가 있을 때 PUT |

---

#### `DELETE /api/v1/todos/{id}` — TODO 삭제 (하드 삭제)
#### `PATCH /api/v1/todos/{id}/status` — 상태 변경 (드래그앤드롭)
#### `PUT /api/v1/todos/reorder` — 순서 변경

---

### 4.9 일정 API (`/api/v1/schedules`)

#### `POST /api/v1/schedules` — 일정 생성

**Request Body — `ScheduleCreateRequest`:**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `projectId` | Long | O | 프로젝트 ID |
| `title` | String | O | 최대 200자 |
| `description` | String | X | 최대 1000자 |
| `startTime` | LocalDateTime | O | 시작 일시 |
| `endTime` | LocalDateTime | O | 종료 일시 |
| `allDay` | boolean | X | 종일 여부 (기본: false) |
| `notifyBefore` | Integer | X | 알림 (분 단위: 5/10/15/30/60) |

**Response — `ScheduleResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 일정 ID |
| `title` | String | 제목 |
| `description` | String | 설명 |
| `startTime` | LocalDateTime | 시작 일시 |
| `endTime` | LocalDateTime | 종료 일시 |
| `allDay` | boolean | 종일 여부 |
| `notifyBefore` | Integer | 알림 시간 |
| `notified` | boolean | 알림 발송 여부 |
| `projectId` | Long | 프로젝트 ID |
| `createdAt` | LocalDateTime | 생성일시 |

---

#### `GET /api/v1/schedules` — 내 일정 전체 조회

**프론트 사용**: `loadSchedules()`에서 호출 → `projectId === PROJECT_ID`로 클라이언트 필터링

---

#### `GET /api/v1/schedules/{id}` — 일정 상세 조회

**프론트 사용**: `editSchedule(id)` — 수정 모달에 데이터 로드

---

#### `PUT /api/v1/schedules/{id}` — 일정 수정

**프론트 사용**: `saveSchedule()` — scheduleId가 있을 때 PUT

---

#### `DELETE /api/v1/schedules/{id}` — 일정 삭제 (하드 삭제)

#### `GET /api/v1/schedules/range?start={start}&end={end}` — 기간별 조회

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `start` | LocalDateTime | O | 시작 일시 (ISO 형식) |
| `end` | LocalDateTime | O | 종료 일시 (ISO 형식) |

---

### 4.10 알림 API (`/api/v1/notifications`)

#### `GET /api/v1/notifications` — 전체 알림 조회

**프론트 사용**: `loadNotifications()` — 알림 패널 드롭다운에 목록 렌더링

**Response — `NotificationResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 알림 ID |
| `title` | String | 제목 |
| `content` | String | 내용 |
| `type` | String (NotificationType) | 알림 타입 |
| `isRead` | boolean | 읽음 여부 |
| `readAt` | LocalDateTime | 읽은 시각 |
| `createdAt` | LocalDateTime | 생성일시 |

---

#### `GET /api/v1/notifications/unread` — 읽지 않은 알림 조회
#### `GET /api/v1/notifications/unread-count` — 읽지 않은 알림 수

**프론트 사용**: `updateNotificationBadge()` — 벨 아이콘 뱃지 숫자 갱신

---

#### `PATCH /api/v1/notifications/{id}/read` — 개별 읽음 처리

**프론트 사용**: `markAsRead(id, btn)` — 해당 알림의 unread 클래스 제거 + 뱃지 갱신

---

#### `PATCH /api/v1/notifications/read-all` — 전체 읽음 처리

**프론트 사용**: `markAllAsRead()` — 패널 내 모든 알림 읽음 처리 + 뱃지 갱신

---

#### `GET /api/v1/notifications/stream` — SSE 실시간 알림 스트림

| 항목 | 내용 |
|------|------|
| **메서드** | `NotificationController.subscribe()` |
| **접근 권한** | 인증된 사용자 (**세션 기반** — 웹 필터 체인) |
| **응답** | `SseEmitter` (Server-Sent Events) |

**SSE 이벤트 종류:**

| 이벤트 이름 | 데이터 | 설명 |
|------------|--------|------|
| `connect` | - | 연결 성공 확인 |
| `notification` | JSON (NotificationResponse) | 새 알림 수신 |

**프론트 사용 (`connectSSE()`):**
1. `new EventSource('/api/v1/notifications/stream')` — 세션 쿠키로 인증
2. `notification` 이벤트 → 토스트 알림 표시 + 뱃지 갱신 + 패널 열려있으면 새로고침
3. 연결 오류 시 5초 후 자동 재연결

**@Scheduled 일정 알림:**
- 60초마다 `notifyBefore` 조건에 맞는 일정 검사
- 조건 충족 시 `Notification` DB 저장 + SSE로 실시간 푸시

---

### 4.11 즐겨찾기 API (`/api/v1/favorites`)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/v1/favorites` | 즐겨찾기 추가 (projectId) |
| GET | `/api/v1/favorites` | 내 즐겨찾기 목록 |
| DELETE | `/api/v1/favorites/{projectId}` | 즐겨찾기 제거 |
| PUT | `/api/v1/favorites/reorder` | 순서 변경 (projectIds) |

**Response — `FavoriteProjectResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 즐겨찾기 ID |
| `projectId` | Long | 프로젝트 ID |
| `projectName` | String | 프로젝트 이름 |
| `projectType` | ProjectType | 프로젝트 타입 |
| `sortOrder` | Integer | 정렬 순서 |

---

### 4.12 부서 API (`/api/v1/admin/departments`)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/v1/admin/departments` | 부서 생성 (+ 워크스페이스/보고 프로젝트 자동 생성) |
| GET | `/api/v1/admin/departments` | 전체 부서 목록 |
| GET | `/api/v1/admin/departments/{id}` | 부서 상세 |
| PUT | `/api/v1/admin/departments/{id}` | 부서 수정 (name, color) |
| DELETE | `/api/v1/admin/departments/{id}` | 부서 소프트 삭제 |

**Response — `DepartmentResponse`:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `id` | Long | 부서 ID |
| `name` | String | 부서명 |
| `color` | String | 색상 코드 (#FFFFFF) |
| `createdAt` | LocalDateTime | 생성일시 |

---

## 5. 공통 컴포넌트

### 5.1 레이아웃 프래그먼트 (`fragments/layout.html`)

#### 사이드바 (`th:fragment="sidebar(currentPage)"`)

```
┌───────────────────────┐
│  [T] TaskFlow          │
├───────────────────────┤
│  [ADMIN] 관리 메뉴     │ ← sec:authorize="hasRole('ADMIN')"
│    ├─ 📊 Dashboard     │
│    ├─ 🏢 Departments   │
│    ├─ 👥 Users         │
│    └─ 📁 Projects      │
├───────────────────────┤
│  사용자 메뉴           │
│    ├─ 🏠 Dashboard     │
│    └─ ⚙ Settings       │ ← 신규 추가
├───────────────────────┤
│  Favorites             │
│    ├─ ★ 프로젝트 A     │ ← loadSidebarFavorites()
│    └─ ★ 프로젝트 B     │
├───────────────────────┤
│  [U] 사용자이름        │
│      역할              │
│  [⏻ 로그아웃]          │
└───────────────────────┘
```

- `currentPage` 파라미터로 활성 메뉴 하이라이팅
- ADMIN 메뉴는 Spring Security `sec:authorize` 태그로 조건부 표시
- 즐겨찾기 목록은 `common.js`의 `loadSidebarFavorites()`로 동적 로드

#### 헤더 (`th:fragment="header(pageTitle)"`)

```
┌─────────────────────────────────────────────────┐
│  [Page Title]                    [🔔 (N)] ←─────│─── 알림 버튼
│                                  ┌──────────────┤
│                                  │ Notifications │ ← 알림 드롭다운
│                                  │  [Mark all]   │   패널 (open 시)
│                                  │ ┌────────────┤│
│                                  │ │ Title      ││
│                                  │ │ Content    ││
│                                  │ │ 5m ago [Read]│
│                                  │ ├────────────┤│
│                                  │ │ Title      ││
│                                  │ │ 2h ago     ││
│                                  │ └────────────┘│
│                                  └──────────────┘
└─────────────────────────────────────────────────┘
```

**알림 패널 동작:**
1. 🔔 클릭 → `toggleNotificationPanel()` → 패널 열림/닫힘 토글
2. 열릴 때 `loadNotifications()` 호출 → 알림 목록 렌더링
3. 각 알림: 제목, 내용, 상대 시간(m ago/h ago/d ago), 읽음 버튼
4. 읽지 않은 알림: `.unread` 클래스 (좌측 보라색 보더 + 배경)
5. "Mark all read" 버튼 → `markAllAsRead()`
6. 패널 외부 클릭 → 자동 닫힘 (`document.addEventListener('click')`)

---

### 5.2 CSS 테마 시스템 (`app-common.css`)

**Glassmorphism 디자인 변수:**

| 변수 그룹 | 주요 변수 |
|-----------|-----------|
| 배경/블롭 | `--bg-base`, `--blob-1/2/3` |
| 글래스 | `--glass-sidebar/header/card`, `--blur-amount: 16px` |
| 텍스트 | `--text-primary/secondary/muted/heading` |
| 액센트 | `--accent: #a78bfa`, `--accent-2`, `--accent-3` |
| 시맨틱 | `--success/warning/danger/info` |
| 입력 | `--input-bg/border/focus-border/focus-glow` |
| 테이블 | `--table-header-bg/row-hover/border` |

**주요 컴포넌트 스타일:**

| 컴포넌트 | 클래스 | 설명 |
|----------|--------|------|
| 사이드바 | `.sidebar` | 260px 고정, glass 배경, 스크롤 |
| 헤더 | `.top-header` | 64px, sticky, glass 배경 |
| 카드 | `.card` | glass 배경, 16px 라운딩, hover 효과 |
| 버튼 | `.btn-primary/danger/ghost/sm` | 글래스 스타일 버튼 |
| 모달 | `.modal-overlay.active` | 백드롭 블러, 중앙 정렬 |
| 칸반 | `.kanban-board/column/card` | 4열 그리드, 드래그 가능 카드 |
| 토스트 | `.toast-container > .toast` | 우상단 고정, 슬라이드 애니메이션 |
| 뱃지 | `.badge-*` | 색상별 라운드 태그 |
| 알림 패널 | `.notification-panel` | 360px 드롭다운, 최대 460px 높이 |
| 설정 | `.settings-grid` | 2열 그리드, 테마 옵션 버튼 |

---

## 6. 프론트엔드 JavaScript 상세

### 6.1 `common.js` — 공통 기능

| 함수 | 매개변수 | 역할 |
|------|----------|------|
| `apiFetch(url, options)` | url, options={} | JWT Bearer 헤더 포함 fetch. 401 시 자동 토큰 갱신 후 재시도 |
| `refreshToken()` | - | `POST /api/v1/auth/refresh` → localStorage 토큰 쌍 갱신 |
| `logout()` | - | 서버 로그아웃 API + localStorage 클리어 + 로그인 리다이렉트 |
| `showToast(message, type)` | message, type='info' | 우상단 토스트 (3초 후 자동 소멸, 슬라이드 애니메이션) |
| `openModal(modalId)` | modalId | `.active` 클래스 추가 |
| `closeModal(modalId)` | modalId | `.active` 클래스 제거 |
| `toggleNotificationPanel()` | - | 알림 패널 열기/닫기 토글. 열 때 `loadNotifications()` |
| `loadNotifications()` | - | `GET /notifications` → 알림 목록 HTML 렌더링 (unread 표시) |
| `markAsRead(id, btn)` | id, btn | `PATCH /{id}/read` → DOM에서 unread 클래스 제거 + 뱃지 갱신 |
| `markAllAsRead()` | - | `PATCH /read-all` → 뱃지 갱신 + 목록 새로고침 |
| `connectSSE()` | - | `EventSource` 연결. notification 이벤트 시 토스트+뱃지+패널 갱신 |
| `updateNotificationBadge()` | - | `GET /unread-count` → 뱃지 숫자/표시 갱신 |
| `loadSidebarFavorites()` | - | `GET /favorites` → 사이드바 즐겨찾기 목록 렌더링 |
| `escapeHtml(text)` | text | XSS 방지용 HTML 이스케이프 |
| `formatTimeAgo(dateStr)` | dateStr | 상대 시간 포맷 (Just now, 5m ago, 2h ago, 3d ago) |

**초기화 (`DOMContentLoaded`):**
```javascript
if (localStorage.getItem('accessToken')) {
    updateNotificationBadge();
    loadSidebarFavorites();
    connectSSE();
}
```

---

### 6.2 `project-detail.js` — 프로젝트 상세 페이지

| 함수 | 매개변수 | 역할 |
|------|----------|------|
| `loadTodos()` | - | `GET /todos?projectId=` → 4개 컬럼에 카드 분배 + 카운트 갱신 |
| `createTodoCard(todo)` | todo | 드래그 가능 카드 DOM 생성 (제목, 설명, 날짜, ✎편집, ✖삭제) |
| `openAddTodoModal()` | - | 폼 초기화, 타이틀 "Add TODO", 모달 열기 |
| `editTodo(id)` | id | `GET /todos?projectId=` → ID 검색 → 폼 채우기, 타이틀 "Edit TODO" |
| `saveTodo()` | - | id 유무에 따라 POST(신규) 또는 PUT(수정) → `loadTodos()` |
| `deleteTodo(id)` | id | confirm → `DELETE /todos/{id}` → `loadTodos()` |
| `dropTodo(event, newStatus)` | event, newStatus | `PATCH /todos/{id}/status` → `loadTodos()` |
| `loadSchedules()` | - | `GET /schedules` → `projectId` 필터 → 일정 목록 렌더링 |
| `openAddScheduleModal()` | - | 폼 초기화, 타이틀 "Add Schedule", 모달 열기 |
| `editSchedule(id)` | id | `GET /schedules/{id}` → 폼 채우기, 타이틀 "Edit Schedule" |
| `saveSchedule()` | - | id 유무에 따라 POST/PUT → `loadSchedules()` |
| `deleteSchedule(id)` | id | confirm → `DELETE /schedules/{id}` → `loadSchedules()` |
| `openProjectSettings()` | - | 프로젝트명/설명 폼 채우기 → 설정 모달 열기 |
| `saveProjectSettings()` | - | `PUT /projects/{id}` → 페이지 리로드 |
| `deleteProject()` | - | confirm → `DELETE /projects/{id}` → `/dashboard` 리다이렉트 |
| `loadProjectMembers()` | - | `GET /projects/{id}/members` → 멤버 목록 (아바타+이름+이메일+역할) |
| `toggleProjectFavorite(btn)` | btn | 즐겨찾기 토글 (POST/DELETE) → 사이드바 갱신 |
| `formatDate(dateStr)` | dateStr | YYYY-MM-DD 추출 |
| `formatDateTime(dateStr)` | dateStr | MM-DD HH:MM 추출 |

**초기화 분기 (`DOMContentLoaded`):**
```javascript
if (PROJECT_TYPE === 'TODO')           → loadTodos()
else if (PROJECT_TYPE === 'SCHEDULE')  → loadSchedules()
else if (GENERAL or REPORT)            → loadProjectMembers()
```

---

### 6.3 `settings.js` — 설정 페이지

| 함수 | 매개변수 | 역할 |
|------|----------|------|
| `loadProfile()` | - | `GET /users/me` → 폼+정보 채우기, 테마 선택 표시 |
| `selectTheme(theme)` | theme | `selectedTheme` 변수 갱신 + `.selected` 클래스 토글 |
| `updateThemeSelection()` | - | 테마 버튼 DOM에 `.selected` 클래스 동기화 |
| `saveProfile()` | - | `PUT /users/me` → name, profileImage, theme 전송 |
| `changePassword()` | - | 3필드 검증 → `PATCH /users/me/password` → 폼 초기화 |

**초기화:** `DOMContentLoaded` → `loadProfile()`

---

### 6.4 `admin-users.js` — 관리자 사용자 관리

| 함수 | 매개변수 | 역할 |
|------|----------|------|
| `loadUsers()` | - | `GET /admin/users` → 테이블 렌더링 (뱃지, Edit/Projects/Deactivate 버튼) |
| `openAddUserModal()` | - | 폼 초기화, 비밀번호 placeholder 리셋, 타이틀 "Add User" |
| `editUser(id)` | id | 사용자 목록에서 ID 검색 → 폼 채우기 (부서명 매칭), 타이틀 "Edit User" |
| `saveUser()` | - | id 유무에 따라 POST/PUT, 비밀번호 신규 시만 필수 검증 |
| `deactivateUser(id)` | id | confirm → `DELETE /admin/users/{id}` |
| `viewUserProjects(userId)` | userId | `GET /admin/users/{id}/projects` → 프로젝트 모달 |
| `formatDate(dateStr)` | dateStr | YYYY-MM-DD 추출 |

**초기화:** `DOMContentLoaded` → `loadUsers()`

---

### 6.5 기타 JavaScript

| 파일 | 역할 |
|------|------|
| `dashboard.js` | 대시보드 프로젝트 카드 즐겨찾기 토글 |
| `admin-departments.js` | 부서 CRUD (모달, 컬러 피커) |
| `admin-projects.js` | 프로젝트 목록 조회/삭제 |
| `sidebar.js` | 즐겨찾기 드래그앤드롭 순서 변경 |

---

## 7. 네비게이션 플로우

```
/ ─────────────────────────→ /dashboard (리다이렉트)

[비인증 상태]
├── /auth/login ←──────────→ /auth/signup
│       │
│       └── 로그인 성공 ──→ /dashboard
│
[인증 상태]
├── /dashboard (메인 허브)
│   ├── 프로젝트 카드 클릭 ──→ /projects/{id}
│   │   ├── TODO 프로젝트 → 칸반 보드 (CRUD + 드래그앤드롭)
│   │   ├── SCHEDULE 프로젝트 → 일정 목록 (CRUD)
│   │   └── GENERAL/REPORT → 프로젝트 정보 + 멤버 목록
│   │   └── (공통) ⚙ 프로젝트 설정 모달 (수정/삭제)
│   │   └── (공통) 🔔 알림 드롭다운 패널
│   └── 사이드바 즐겨찾기 ──→ /projects/{id}
│
├── /settings (프로필 설정)
│   ├── 프로필 수정 (이름, 이미지 URL, 테마)
│   └── 비밀번호 변경
│
[ADMIN 전용]
├── /admin/dashboard (통계 개요)
│   ├── 퀵 액션 ──→ /admin/departments
│   ├── 퀵 액션 ──→ /admin/users
│   └── 퀵 액션 ──→ /admin/projects
├── /admin/departments (부서 CRUD)
├── /admin/users (사용자 CRUD + Edit 버튼)
└── /admin/projects (프로젝트 조회/삭제)

[개발/샘플]
├── /sample/showcase (디자인 시스템 데모)
└── /board/write (TOAST UI 에디터 데모)
```

---

## 8. 기능별 동작 플로우 상세

### 8.1 알림 시스템 전체 플로우

```
[서버] @Scheduled (60초 간격)
  │
  ├─ 1. 일정 조회: notifyBefore 분 이내 & notified=false
  ├─ 2. Notification 엔티티 생성 → DB 저장
  ├─ 3. schedule.notified = true 로 갱신
  └─ 4. SseEmitterService.send(userId, notification) → SSE 푸시
         │
         ▼
[클라이언트] EventSource('/api/v1/notifications/stream')
  │
  ├─ 'notification' 이벤트 수신
  │   ├─ showToast(title, 'info') → 우상단 토스트
  │   ├─ updateNotificationBadge() → 🔔 뱃지 숫자 갱신
  │   └─ 패널 열린 경우 → loadNotifications() → 목록 새로고침
  │
  └─ 사용자 인터랙션
      ├─ 🔔 클릭 → toggleNotificationPanel()
      │   └─ loadNotifications() → 알림 목록 렌더링
      ├─ [Read] 클릭 → markAsRead(id) → PATCH /{id}/read
      └─ [Mark all read] → markAllAsRead() → PATCH /read-all
```

### 8.2 TODO 생명주기 플로우

```
[+ Add TODO] 클릭
  │
  ├─ openAddTodoModal() → 빈 모달 열기
  ├─ 사용자 입력: 제목(필수), 설명(선택)
  └─ saveTodo()
      └─ POST /api/v1/todos → loadTodos() → 칸반 보드 갱신

[칸반 카드 ✎] 클릭
  │
  ├─ editTodo(id) → GET /todos?projectId= → 해당 TODO 찾기
  ├─ 모달에 기존 데이터 로드 (타이틀: "Edit TODO")
  └─ saveTodo()
      └─ PUT /api/v1/todos/{id} → loadTodos()

[칸반 카드 드래그]
  │
  ├─ dragstart → todoId 저장 + .dragging 클래스
  ├─ 다른 컬럼에 drop
  └─ dropTodo(event, newStatus)
      └─ PATCH /api/v1/todos/{id}/status → loadTodos()

[칸반 카드 ✖] 클릭
  │
  ├─ confirm 다이얼로그
  └─ deleteTodo(id)
      └─ DELETE /api/v1/todos/{id} → loadTodos()
```

### 8.3 일정 생명주기 플로우

```
[+ Add Schedule] 클릭
  │
  ├─ openAddScheduleModal() → 빈 모달 열기
  ├─ 사용자 입력: 제목(필수), 설명, 시작/종료 시간(필수), 종일, 알림
  └─ saveSchedule()
      └─ POST /api/v1/schedules → loadSchedules() → 일정 목록 갱신

[일정 Edit] 클릭
  │
  ├─ editSchedule(id) → GET /schedules/{id} → 상세 데이터 조회
  ├─ 모달에 기존 데이터 로드 (datetime-local 포맷 변환)
  └─ saveSchedule()
      └─ PUT /api/v1/schedules/{id} → loadSchedules()

[일정 Delete] 클릭
  │
  ├─ confirm 다이얼로그
  └─ deleteSchedule(id)
      └─ DELETE /api/v1/schedules/{id} → loadSchedules()
```

### 8.4 프로젝트 설정 플로우

```
[⚙ 기어 아이콘] 클릭
  │
  ├─ openProjectSettings() → PROJECT_NAME/DESC로 폼 채우기
  ├─ 사용자 수정: 프로젝트명(필수), 설명(선택)
  │
  ├── [Save] 클릭
  │   └─ saveProjectSettings()
  │       └─ PUT /api/v1/projects/{id} → 페이지 리로드
  │
  └── [Delete Project] 클릭
      └─ deleteProject()
          ├─ confirm 다이얼로그 (2중 확인)
          └─ DELETE /api/v1/projects/{id} → /dashboard 리다이렉트
```

### 8.5 비밀번호 변경 플로우

```
[/settings 페이지] → Change Password 섹션
  │
  ├─ 사용자 입력: 현재 비밀번호, 새 비밀번호(8자+), 확인
  ├─ changePassword()
  │
  ├── [클라이언트 검증]
  │   ├─ 세 필드 모두 입력 확인
  │   ├─ 새 비밀번호 8자 이상 확인
  │   └─ 새 비밀번호 == 확인 비밀번호 일치 확인
  │
  └── PATCH /api/v1/users/me/password
      │
      ├── [서버 검증 — UserService.changePassword()]
      │   ├─ 이메일로 사용자 조회 (USER_NOT_FOUND)
      │   ├─ BCrypt.matches(currentPassword) (INVALID_PASSWORD)
      │   └─ user.changePassword(encode(newPassword))
      │
      ├── 성공 → 토스트 "Password changed" + 폼 초기화
      └── 실패 → 에러 메시지 토스트 표시
```

### 8.6 관리자 사용자 수정 플로우

```
[Admin Users 테이블 - Edit 버튼] 클릭
  │
  ├─ editUser(id)
  │   ├─ GET /api/v1/admin/users → 목록에서 해당 ID 검색
  │   ├─ 폼 채우기: 이름, 이메일, 역할
  │   ├─ 비밀번호: 빈값 (placeholder "Leave empty to keep current")
  │   ├─ 부서: departmentName과 드롭다운 option.text 비교 매칭
  │   └─ 모달 타이틀: "Edit User"
  │
  └── [Save] 클릭 → saveUser()
      ├─ userId 존재 → PUT /api/v1/admin/users/{id}
      ├─ 비밀번호 비어있으면 기존 유지 (서버측 처리)
      └─ 성공 → "User updated" 토스트 + loadUsers()
```

---

## 9. 엔드포인트 요약 통계

### 전체 현황

| 구분 | 수량 |
|------|------|
| **SSR 웹 페이지** | 11개 URL |
| **REST API 엔드포인트** | 51개 |
| **SSE 스트림** | 1개 |
| **총 엔드포인트** | **63개** |

### SSR 웹 페이지 목록

| # | URL | 컨트롤러 | 접근 권한 |
|---|-----|----------|-----------|
| 1 | `/` | `DashboardWebController` | 인증 (→ /dashboard) |
| 2 | `/auth/login` | `AuthPageController` | 공개 |
| 3 | `/auth/signup` | `AuthPageController` | 공개 |
| 4 | `/dashboard` | `DashboardWebController` | 인증 |
| 5 | `/settings` | `DashboardWebController` | 인증 |
| 6 | `/projects/{id}` | `ProjectWebController` | 인증 |
| 7 | `/admin/dashboard` | `AdminWebController` | ADMIN |
| 8 | `/admin/departments` | `AdminWebController` | ADMIN |
| 9 | `/admin/users` | `AdminWebController` | ADMIN |
| 10 | `/admin/projects` | `AdminWebController` | ADMIN |
| 11 | `/sample/showcase` | `SampleController` | 인증 |

### REST API — 도메인별

| 도메인 | 엔드포인트 수 |
|--------|:---:|
| Authentication | 4 |
| User (일반) | 3 |
| User (관리자) | 5 |
| Workspace | 5 |
| Workspace Members | 4 |
| Project | 5 |
| Project Members | 3 |
| TODO | 6 |
| Schedule | 6 |
| Notification | 6 (5 REST + 1 SSE) |
| Favorite | 4 |
| Department | 5 |

### REST API — HTTP 메서드별

| 메서드 | 수량 | 비율 |
|--------|:---:|:---:|
| GET | 21 | 41% |
| POST | 11 | 22% |
| PUT | 8 | 16% |
| DELETE | 8 | 16% |
| PATCH | 4 | 8% |

### 접근 권한별

| 권한 | 엔드포인트 수 |
|------|:---:|
| 공개 (permitAll) | 4 |
| 인증된 사용자 | 37 |
| ADMIN 전용 | 10 |

### 삭제 방식

| 대상 | 삭제 방식 |
|------|----------|
| Workspace | 소프트 삭제 |
| Project | 소프트 삭제 |
| Department | 소프트 삭제 |
| User | 소프트 삭제 (INACTIVE) |
| TODO | **하드 삭제** |
| Schedule | **하드 삭제** |
| RefreshToken | **하드 삭제** |

### 파일 구성 요약

| 카테고리 | 파일 수 |
|----------|:---:|
| Java 소스 (컨트롤러/서비스/엔티티/DTO/설정) | ~50개 |
| Thymeleaf 템플릿 | 12개 |
| JavaScript | 8개 |
| CSS | 3개 |

---

> **문서 끝** — 이 문서는 TaskFlow-Web 프로젝트의 모든 URL 엔드포인트, 기능, UI 인터랙션, 동작 플로우를 분석한 결과입니다. 최근 구현된 알림 패널, SSE 활성화, TODO/일정 수정 UI, 프로젝트 설정, 사용자 설정/비밀번호 변경, 관리자 사용자 수정 기능이 모두 반영되어 있습니다.
