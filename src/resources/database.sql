-- =========================================
-- Work Calendar DB (MySQL)
-- 테이블 최소화 : users(회원) + booking(일정) 2개만 사용
-- =========================================

CREATE DATABASE IF NOT EXISTS work_calendar DEFAULT CHARACTER SET utf8mb4;
USE work_calendar;

-- 1. 회원 테이블 (이미 있으면 건너뜀 -> 재실행해도 에러 안 남)
CREATE TABLE IF NOT EXISTS users (
    user_id             INT          AUTO_INCREMENT PRIMARY KEY,   -- 회원 번호
    username            VARCHAR(50)  NOT NULL UNIQUE,              -- 로그인 아이디
    password            VARCHAR(100) NOT NULL,                     -- 비밀번호
    name                VARCHAR(50)  NOT NULL,                     -- 이름
    profile_image       VARCHAR(255) NULL,                         -- 프로필 사진 파일명
    google_ical_url     VARCHAR(500) NULL,                         -- 구글 캘린더 비공개 iCal 주소
    notion_token        VARCHAR(200) NULL,                         -- Notion Integration 토큰
    notion_database_id  VARCHAR(100) NULL                          -- Notion 데이터베이스 ID
);

-- 이미 users 테이블이 있던 경우(아래 컬럼들이 없던 예전 버전) 대비 : 컬럼이 없을 때만 추가
SET @col_exists = (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'profile_image');
SET @ddl = IF(@col_exists = 0, 'ALTER TABLE users ADD COLUMN profile_image VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists = (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'google_ical_url');
SET @ddl = IF(@col_exists = 0, 'ALTER TABLE users ADD COLUMN google_ical_url VARCHAR(500) NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists = (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'notion_token');
SET @ddl = IF(@col_exists = 0, 'ALTER TABLE users ADD COLUMN notion_token VARCHAR(200) NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists = (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'users' AND column_name = 'notion_database_id');
SET @ddl = IF(@col_exists = 0, 'ALTER TABLE users ADD COLUMN notion_database_id VARCHAR(100) NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 일정(예약) 테이블 (이미 있으면 건너뜀 -> 재실행해도 에러 안 남)
CREATE TABLE IF NOT EXISTS booking (
    booking_id INT          AUTO_INCREMENT PRIMARY KEY,   -- 일정 번호
    user_id    INT          NOT NULL,                     -- 누구의 일정인지 (users FK)
    category   VARCHAR(20)  NOT NULL,                     -- WORK / PERSONAL
    book_date  DATE         NOT NULL,                     -- 일정 날짜
    time_slot  VARCHAR(20)  NOT NULL,                     -- 예: 10:00 - 11:00
    title      VARCHAR(100) NOT NULL,                     -- 일정 제목
    content    VARCHAR(1000) NULL,                        -- 일정 메모 내용
    CONSTRAINT fk_booking_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- 이미 booking 테이블이 있던 경우(제목/내용 컬럼이 없던 예전 버전) 대비 : 컬럼이 없을 때만 추가
-- (MySQL 은 ALTER TABLE ADD COLUMN IF NOT EXISTS 문법을 지원하지 않아 information_schema 로 직접 확인한다)
SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'booking' AND column_name = 'title'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE booking ADD COLUMN title VARCHAR(100) NOT NULL DEFAULT \'\' AFTER time_slot',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'booking' AND column_name = 'content'
);
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE booking ADD COLUMN content VARCHAR(1000) NULL AFTER title',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 테스트용 회원 (아이디: admin / 비밀번호: 1234) : 이미 있으면 건너뜀
INSERT IGNORE INTO users (username, password, name) VALUES ('admin', '1234', '관리자');
