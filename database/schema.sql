-- SmartWaste AI database schema (MySQL 8+). Safe to run more than once.
-- All timestamps are written by the Java application (never by DB defaults) so time zones stay consistent.

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    phone         VARCHAR(15)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    address       VARCHAR(255) NOT NULL,
    area          VARCHAR(100) NOT NULL,
    created_at    DATETIME     NOT NULL,
    updated_at    DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS admins (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'OFFICER',   -- ADMIN or OFFICER
    created_at    DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_admins_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS complaints (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    complaint_code     VARCHAR(40)  NOT NULL,                 -- e.g. SWM-2026-00001
    user_id            BIGINT       NOT NULL,
    title              VARCHAR(150) NOT NULL,
    description        TEXT         NOT NULL,
    category           VARCHAR(30)  NOT NULL,                 -- category chosen by the citizen
    location           VARCHAR(255) NOT NULL,
    area               VARCHAR(100) NOT NULL,
    incident_date      DATE         NOT NULL,
    additional_details TEXT         NULL,
    image_path         VARCHAR(255) NULL,
    priority           VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM', -- LOW, MEDIUM, HIGH, CRITICAL (staff can override)
    status             VARCHAR(20)  NOT NULL DEFAULT 'SUBMITTED',
    assigned_admin_id  BIGINT       NULL,
    resolution_notes   TEXT         NULL,
    created_at         DATETIME     NOT NULL,
    updated_at         DATETIME     NOT NULL,
    resolved_at        DATETIME     NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_complaints_code (complaint_code),
    KEY idx_complaints_user (user_id),
    KEY idx_complaints_status (status),
    KEY idx_complaints_area (area),
    KEY idx_complaints_category (category),
    KEY idx_complaints_created (created_at),
    CONSTRAINT fk_complaints_user  FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_complaints_admin FOREIGN KEY (assigned_admin_id) REFERENCES admins (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS complaint_ai_analysis (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    complaint_id     BIGINT       NOT NULL,
    ai_category      VARCHAR(30)  NOT NULL,
    ai_priority      VARCHAR(10)  NOT NULL,
    ai_summary       VARCHAR(500) NOT NULL,
    suggested_action VARCHAR(500) NOT NULL,
    reason           VARCHAR(300) NULL,
    confidence       VARCHAR(10)  NULL,                       -- High/Medium/Low as reported by the AI model; NULL for the rule-based fallback
    analysis_source  VARCHAR(30)  NOT NULL,                   -- AI_MODEL or RULE_BASED_FALLBACK
    created_at       DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_complaint (complaint_id),
    CONSTRAINT fk_analysis_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS complaint_status_history (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    complaint_id BIGINT       NOT NULL,
    old_status   VARCHAR(20)  NULL,
    new_status   VARCHAR(20)  NOT NULL,
    changed_by   VARCHAR(120) NOT NULL,
    remarks      VARCHAR(500) NULL,
    created_at   DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_history_complaint (complaint_id),
    CONSTRAINT fk_history_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS admin_actions (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    admin_id     BIGINT       NOT NULL,
    complaint_id BIGINT       NOT NULL,
    action       VARCHAR(40)  NOT NULL,
    description  VARCHAR(500) NOT NULL,
    created_at   DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_actions_complaint (complaint_id),
    CONSTRAINT fk_actions_admin     FOREIGN KEY (admin_id)     REFERENCES admins (id)     ON DELETE CASCADE,
    CONSTRAINT fk_actions_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS notifications (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    complaint_id BIGINT       NULL,
    message      VARCHAR(300) NOT NULL,
    is_read      TINYINT(1)   NOT NULL DEFAULT 0,
    created_at   DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_notifications_user (user_id, is_read),
    CONSTRAINT fk_notifications_user      FOREIGN KEY (user_id)      REFERENCES users (id)      ON DELETE CASCADE,
    CONSTRAINT fk_notifications_complaint FOREIGN KEY (complaint_id) REFERENCES complaints (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
