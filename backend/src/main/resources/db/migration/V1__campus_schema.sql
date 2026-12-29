-- MySQL 8.4 / InnoDB. Run once in a new, selected schema.
SET NAMES utf8mb4;
SET time_zone = '+08:00';

CREATE TABLE sys_user (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 username VARCHAR(32) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL,
 role_code ENUM('STUDENT','ADMIN') NOT NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE,
 session_version BIGINT NOT NULL DEFAULT 0,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK (username REGEXP '^[a-zA-Z0-9_]{4,32}$')
) COMMENT='登录账号，禁用或改密时递增会话版本';

CREATE TABLE student_profile (
 student_no VARCHAR(32) PRIMARY KEY,
 full_name VARCHAR(60) NOT NULL, college VARCHAR(100) NOT NULL, class_name VARCHAR(100) NOT NULL,
 user_id BIGINT UNIQUE,
 FOREIGN KEY(user_id) REFERENCES sys_user(id)
) COMMENT='名单，未激活时账号为空';

CREATE TABLE account_code (
 student_no VARCHAR(32) NOT NULL, kind ENUM('ACTIVATE','RESET') NOT NULL,
 code_digest BINARY(32) NOT NULL, issued_at DATETIME NOT NULL, expires_at DATETIME NOT NULL,
 used_at DATETIME, issuer_id BIGINT NOT NULL,
 PRIMARY KEY(student_no,kind),
 FOREIGN KEY(student_no) REFERENCES student_profile(student_no),
 FOREIGN KEY(issuer_id) REFERENCES sys_user(id),
 CHECK (expires_at = DATE_ADD(issued_at, INTERVAL 24 HOUR))
) COMMENT='同类重发覆盖旧摘要，禁止保存明文';

CREATE TABLE admin_grant (
 admin_id BIGINT NOT NULL, capability ENUM('STUDENT_MANAGE','PASSWORD_RESET','POLICY_EDIT') NOT NULL,
 PRIMARY KEY(admin_id,capability), FOREIGN KEY(admin_id) REFERENCES sys_user(id)
) COMMENT='全校专项权限';

CREATE TABLE venue (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100) NOT NULL,
 category ENUM('LIBRARY','STUDY','EXAM','BADMINTON','OTHER') NOT NULL,
 capacity INT NOT NULL, description TEXT, cover_url VARCHAR(512),
 location VARCHAR(160), floor_label VARCHAR(30), facilities VARCHAR(255), contact VARCHAR(100),
 enabled BOOLEAN NOT NULL DEFAULT TRUE, revision BIGINT NOT NULL DEFAULT 0,
 CHECK(capacity>0 AND CHAR_LENGTH(TRIM(name))>0)
) COMMENT='场馆行兼作开放规则和检修的并发控制点';

CREATE TABLE admin_venue (
 admin_id BIGINT NOT NULL, venue_id BIGINT NOT NULL,
 PRIMARY KEY(admin_id,venue_id), FOREIGN KEY(admin_id) REFERENCES sys_user(id),
 FOREIGN KEY(venue_id) REFERENCES venue(id)
) COMMENT='分馆授权';

CREATE TABLE venue_resource (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, venue_id BIGINT NOT NULL, code VARCHAR(32) NOT NULL,
 kind ENUM('SEAT','COURT','ROOM') NOT NULL, near_window BOOLEAN NOT NULL DEFAULT FALSE,
 has_socket BOOLEAN NOT NULL DEFAULT FALSE, row_no INT, col_no INT, enabled BOOLEAN NOT NULL DEFAULT TRUE,
 UNIQUE(venue_id,code), UNIQUE(venue_id,row_no,col_no), UNIQUE(id,venue_id),
 FOREIGN KEY(venue_id) REFERENCES venue(id),
 CHECK((row_no IS NULL AND col_no IS NULL) OR
 (row_no IS NOT NULL AND col_no IS NOT NULL AND row_no>0 AND col_no>0))
) COMMENT='最小预约单元';

CREATE TABLE opening_rule (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, venue_id BIGINT NOT NULL,
 iso_day TINYINT, special_date DATE, open_hour TINYINT, close_hour TINYINT,
 UNIQUE(venue_id,iso_day), UNIQUE(venue_id,special_date),
 FOREIGN KEY(venue_id) REFERENCES venue(id),
 CHECK((iso_day IS NULL) <> (special_date IS NULL)),
 CHECK(iso_day BETWEEN 1 AND 7),
 CHECK((open_hour IS NULL AND close_hour IS NULL) OR
 (open_hour IS NOT NULL AND close_hour IS NOT NULL AND open_hour>=0 AND close_hour<=24 AND open_hour<close_hour))
) COMMENT='周一为1，指定日优先，起止均空表示闭馆';

CREATE TABLE announcement (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, venue_id BIGINT NOT NULL, author_id BIGINT NOT NULL,
 title VARCHAR(120) NOT NULL, body TEXT NOT NULL, starts_at DATETIME NOT NULL, ends_at DATETIME NOT NULL,
 withdrawn_at DATETIME, INDEX ix_notice(venue_id,starts_at,ends_at),
 FOREIGN KEY(venue_id) REFERENCES venue(id), FOREIGN KEY(author_id) REFERENCES sys_user(id),
 CHECK(ends_at>starts_at)
) COMMENT='场馆公告';

CREATE TABLE booking_policy (
 version_id BIGINT PRIMARY KEY AUTO_INCREMENT, window_days INT NOT NULL DEFAULT 7,
 daily_hours INT NOT NULL DEFAULT 3, pending_limit INT NOT NULL DEFAULT 3,
 cancel_minutes INT NOT NULL DEFAULT 30, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(window_days BETWEEN 1 AND 30 AND daily_hours BETWEEN 1 AND 24
 AND pending_limit BETWEEN 1 AND 30 AND cancel_minutes BETWEEN 1 AND 1440)
) COMMENT='规则快照，只新增版本';

CREATE TABLE policy_current (
 singleton TINYINT PRIMARY KEY, version_id BIGINT NOT NULL,
 CHECK(singleton=1), FOREIGN KEY(version_id) REFERENCES booking_policy(version_id)
) COMMENT='通过切换指针发布规则';
INSERT INTO booking_policy(version_id) VALUES(1);
INSERT INTO policy_current VALUES(1,1);

CREATE TABLE booking_guard (
 student_id BIGINT PRIMARY KEY, FOREIGN KEY(student_id) REFERENCES sys_user(id)
) COMMENT='学生激活时创建，额度检查前按主键加锁';

CREATE TABLE resource_slot (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, resource_id BIGINT NOT NULL, venue_id BIGINT NOT NULL,
 starts_at DATETIME NOT NULL, is_open BOOLEAN NOT NULL DEFAULT TRUE,
 lock_reason VARCHAR(200), locked_by BIGINT, locked_at DATETIME,
 UNIQUE(resource_id,starts_at), UNIQUE(id,venue_id,starts_at),
 INDEX ix_calendar(venue_id,starts_at,is_open),
 FOREIGN KEY(resource_id,venue_id) REFERENCES venue_resource(id,venue_id),
 FOREIGN KEY(locked_by) REFERENCES sys_user(id),
 CHECK(MINUTE(starts_at)=0 AND SECOND(starts_at)=0),
 CHECK((locked_by IS NULL AND lock_reason IS NULL AND locked_at IS NULL) OR
 (locked_by IS NOT NULL AND lock_reason IS NOT NULL AND CHAR_LENGTH(TRIM(lock_reason))>0 AND locked_at IS NOT NULL))
) COMMENT='北京时间固定一小时，检修独立于开放标记';

CREATE TABLE reservation (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL,
 slot_id BIGINT NOT NULL, venue_id BIGINT NOT NULL, starts_at DATETIME NOT NULL,
 venue_name VARCHAR(100) NOT NULL, resource_code VARCHAR(32) NOT NULL,
 purpose VARCHAR(200) NOT NULL, policy_version BIGINT NOT NULL, cancel_deadline DATETIME NOT NULL,
 status ENUM('PENDING','APPROVED','REJECTED','CANCELLED') NOT NULL DEFAULT 'PENDING',
 moderation ENUM('PASS','MANUAL','VERIFIED') NOT NULL DEFAULT 'MANUAL',
 source_type ENUM('WEB','AI') NOT NULL DEFAULT 'WEB',
 request_key VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL, request_digest BINARY(32) NOT NULL,
 version_no INT NOT NULL DEFAULT 0, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 reviewer_id BIGINT, reviewed_at DATETIME, reject_reason VARCHAR(200),
 cancelled_by BIGINT, cancelled_at DATETIME, cancel_reason VARCHAR(200),
 UNIQUE(student_id,request_key), UNIQUE(id,student_id,slot_id,starts_at),
 INDEX ix_quota(student_id,starts_at,status), INDEX ix_pending(student_id,status,starts_at),
 INDEX ix_report(venue_id,starts_at,status), INDEX ix_timeout(status,starts_at),
 FOREIGN KEY(student_id) REFERENCES booking_guard(student_id),
 FOREIGN KEY(slot_id,venue_id,starts_at) REFERENCES resource_slot(id,venue_id,starts_at),
 FOREIGN KEY(policy_version) REFERENCES booking_policy(version_id),
 FOREIGN KEY(reviewer_id) REFERENCES sys_user(id), FOREIGN KEY(cancelled_by) REFERENCES sys_user(id),
 CHECK(CHAR_LENGTH(TRIM(purpose))>0 AND cancel_deadline<starts_at AND version_no>=0),
 CHECK(status<>'APPROVED' OR (reviewer_id IS NOT NULL AND reviewed_at IS NOT NULL AND moderation<>'MANUAL')),
 CHECK(status<>'REJECTED' OR (reviewed_at IS NOT NULL AND reject_reason IS NOT NULL AND CHAR_LENGTH(TRIM(reject_reason))>0)),
 CHECK(status<>'CANCELLED' OR (cancelled_by IS NOT NULL AND cancelled_at IS NOT NULL AND cancel_reason IS NOT NULL AND CHAR_LENGTH(TRIM(cancel_reason))>0))
) COMMENT='订单历史，订单主键同时作为订单号';

CREATE TABLE active_booking (
 slot_id BIGINT PRIMARY KEY, reservation_id BIGINT NOT NULL UNIQUE, student_id BIGINT NOT NULL,
 starts_at DATETIME NOT NULL, UNIQUE(student_id,starts_at),
 FOREIGN KEY(reservation_id,student_id,slot_id,starts_at) REFERENCES reservation(id,student_id,slot_id,starts_at)
) COMMENT='有效占位，释放时仅删除本单占位';

CREATE TABLE notification (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, reservation_id BIGINT NOT NULL, version_no INT NOT NULL,
 kind ENUM('APPROVED','REJECTED','ADMIN_CANCEL') NOT NULL, body VARCHAR(500) NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, read_at DATETIME,
 UNIQUE(reservation_id,version_no,kind), FOREIGN KEY(reservation_id) REFERENCES reservation(id)
) COMMENT='收件人由订单归属确定';

CREATE TABLE audit_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, actor_id BIGINT, venue_id BIGINT,
 action_code VARCHAR(64) NOT NULL, object_type VARCHAR(32) NOT NULL, object_id VARCHAR(64) NOT NULL,
 outcome VARCHAR(24) NOT NULL, trace_id VARCHAR(64) NOT NULL, details JSON,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX ix_scope(venue_id,created_at), INDEX ix_actor(actor_id,created_at),
 FOREIGN KEY(actor_id) REFERENCES sys_user(id), FOREIGN KEY(venue_id) REFERENCES venue(id)
) COMMENT='系统操作人可空，详情仅存脱敏字段';

CREATE TABLE maintenance_preview (
 token_digest BINARY(32) PRIMARY KEY, admin_id BIGINT NOT NULL, snapshot JSON NOT NULL,
 reason VARCHAR(200) NOT NULL, expires_at DATETIME NOT NULL, consumed_at DATETIME,
 FOREIGN KEY(admin_id) REFERENCES sys_user(id), INDEX ix_preview_exp(expires_at)
) COMMENT='绑定场馆、目标时段、规则和订单版本集合';

CREATE TABLE assistant_context (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, session_digest BINARY(32) NOT NULL,
 revision INT NOT NULL DEFAULT 0, filters JSON NOT NULL, expires_at DATETIME NOT NULL,
 UNIQUE(student_id,session_digest), FOREIGN KEY(student_id) REFERENCES booking_guard(student_id)
) COMMENT='当前会话条件，不存原始聊天记录';

CREATE TABLE booking_draft (
 draft_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
 context_id BIGINT NOT NULL, context_revision INT NOT NULL, slot_id BIGINT NOT NULL,
 purpose VARCHAR(200) NOT NULL, policy_version BIGINT NOT NULL,
 created_at DATETIME NOT NULL, expires_at DATETIME NOT NULL, reservation_id BIGINT UNIQUE,
 FOREIGN KEY(context_id) REFERENCES assistant_context(id), FOREIGN KEY(slot_id) REFERENCES resource_slot(id),
 FOREIGN KEY(policy_version) REFERENCES booking_policy(version_id), FOREIGN KEY(reservation_id) REFERENCES reservation(id),
 INDEX ix_draft_exp(expires_at), CHECK(expires_at=DATE_ADD(created_at, INTERVAL 5 MINUTE))
) COMMENT='未确认草稿无占位，确认成功回填订单号';
