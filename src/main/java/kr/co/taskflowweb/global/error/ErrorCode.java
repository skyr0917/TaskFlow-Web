package kr.co.taskflowweb.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "잘못된 입력값입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C002", "서버 내부 오류가 발생했습니다."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "C003", "접근 권한이 없습니다."),

    // Auth
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "A001", "인증이 필요합니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "A002", "유효하지 않은 토큰입니다."),
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "A003", "만료된 토큰입니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "A004", "유효하지 않은 리프레시 토큰입니다."),

    // User
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "U001", "이미 사용 중인 이메일입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "U002", "사용자를 찾을 수 없습니다."),
    INVALID_PASSWORD(HttpStatus.BAD_REQUEST, "U003", "비밀번호가 일치하지 않습니다."),
    USER_DISABLED(HttpStatus.FORBIDDEN, "U004", "비활성화된 계정입니다."),

    // Workspace
    WORKSPACE_NOT_FOUND(HttpStatus.NOT_FOUND, "W001", "워크스페이스를 찾을 수 없습니다."),
    WORKSPACE_MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "W002", "워크스페이스 멤버를 찾을 수 없습니다."),
    ALREADY_WORKSPACE_MEMBER(HttpStatus.CONFLICT, "W003", "이미 워크스페이스 멤버입니다."),
    CANNOT_REMOVE_OWNER(HttpStatus.BAD_REQUEST, "W004", "워크스페이스 소유자는 제거할 수 없습니다."),

    // Project
    PROJECT_NOT_FOUND(HttpStatus.NOT_FOUND, "P001", "프로젝트를 찾을 수 없습니다."),
    PROJECT_MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "P002", "프로젝트 멤버를 찾을 수 없습니다."),
    ALREADY_PROJECT_MEMBER(HttpStatus.CONFLICT, "P003", "이미 프로젝트 멤버입니다."),
    NOT_WORKSPACE_MEMBER(HttpStatus.BAD_REQUEST, "P004", "워크스페이스 멤버만 프로젝트에 추가할 수 있습니다."),

    // Department
    DEPARTMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "D001", "부서를 찾을 수 없습니다."),
    DUPLICATE_DEPARTMENT_NAME(HttpStatus.CONFLICT, "D002", "이미 존재하는 부서명입니다."),

    // Todo
    TODO_NOT_FOUND(HttpStatus.NOT_FOUND, "T001", "TODO를 찾을 수 없습니다."),

    // Schedule
    SCHEDULE_NOT_FOUND(HttpStatus.NOT_FOUND, "S001", "일정을 찾을 수 없습니다."),
    INVALID_SCHEDULE_TIME(HttpStatus.BAD_REQUEST, "S002", "종료시간은 시작시간 이후여야 합니다."),

    // Notification
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "N001", "알림을 찾을 수 없습니다."),

    // Favorite
    ALREADY_FAVORITED(HttpStatus.CONFLICT, "F001", "이미 즐겨찾기에 추가된 프로젝트입니다."),
    FAVORITE_NOT_FOUND(HttpStatus.NOT_FOUND, "F002", "즐겨찾기를 찾을 수 없습니다.");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
