# ER Diagram — SmartWaste AI

```
USERS ||--o{ COMPLAINTS : "reports"
ADMINS ||--o{ COMPLAINTS : "is assigned to"
COMPLAINTS ||--o| COMPLAINT_AI_ANALYSIS : "has one"
COMPLAINTS ||--o{ COMPLAINT_STATUS_HISTORY : "has many"
COMPLAINTS ||--o{ ADMIN_ACTIONS : "has many"
COMPLAINTS ||--o{ NOTIFICATIONS : "generates"
ADMINS ||--o{ ADMIN_ACTIONS : "performs"
USERS ||--o{ NOTIFICATIONS : "receives"
```

**users** (id PK, name, email UNIQUE, phone, password_hash, address, area, created_at, updated_at)

**admins** (id PK, name, email UNIQUE, password_hash, role[ADMIN|OFFICER], created_at)

**complaints** (id PK, complaint_code UNIQUE e.g. SWM-2026-00001, user_id FK→users,
title, description, category, location, area, incident_date, additional_details,
image_path, priority, status, assigned_admin_id FK→admins, resolution_notes,
created_at, updated_at, resolved_at)

**complaint_ai_analysis** (id PK, complaint_id FK→complaints UNIQUE, ai_category, ai_priority,
ai_summary, suggested_action, reason, confidence, analysis_source[AI_MODEL|RULE_BASED_FALLBACK], created_at)

**complaint_status_history** (id PK, complaint_id FK→complaints, old_status, new_status,
changed_by, remarks, created_at)

**admin_actions** (id PK, admin_id FK→admins, complaint_id FK→complaints, action, description, created_at)

**notifications** (id PK, user_id FK→users, complaint_id FK→complaints, message, is_read, created_at)

Relationships:
- One user has many complaints (1:N).
- One admin/officer may be assigned to many complaints (1:N); a complaint has at most one assigned admin.
- One complaint has exactly one AI analysis row, replaced whenever the analysis is re-run (1:1).
- One complaint has many status-history rows, one per status change (1:N).
- One complaint has many admin-action log rows (1:N).
- One user receives many notifications, most of them tied to one complaint (1:N).
