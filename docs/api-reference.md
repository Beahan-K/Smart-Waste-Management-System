# API Reference — SmartWaste AI

Base URL: `http://localhost:8080`. All endpoints return JSON, except CSV export and the AI-photo upload which uses `multipart/form-data`.
State-changing requests (POST/PUT/DELETE) must include the header `X-Requested-With: XMLHttpRequest` (a lightweight CSRF guard); the
included front-end already adds this automatically.

## Authentication (`/api/auth`)
| Method | Path | Auth | Description |
|---|---|---|---|
| POST | /api/auth/register | none | Create a citizen account |
| POST | /api/auth/login | none | Citizen login (starts a session) |
| POST | /api/auth/admin/login | none | Staff login (starts a session) |
| POST | /api/auth/logout | any | End the session |
| GET  | /api/auth/me | none | Who is logged in (if anyone) |
| POST | /api/auth/forgot-password | none | Reset password (email + phone verification) |

## Citizen (`/api/users`, `/api/complaints`, `/api/notifications`)
| Method | Path | Auth | Description |
|---|---|---|---|
| GET/PUT | /api/users/me | citizen | View / update profile |
| POST | /api/complaints | citizen | Submit a complaint (multipart, optional image) |
| GET  | /api/complaints | citizen | Search/filter/sort/page own complaints |
| GET  | /api/complaints/summary | citizen | Dashboard counts |
| GET  | /api/complaints/{id} | citizen (owner) | Complaint detail |
| PUT  | /api/complaints/{id} | citizen (owner) | Edit (only while Submitted) |
| DELETE | /api/complaints/{id} | citizen (owner) | Withdraw (only while Submitted) |
| GET  | /api/complaints/track/{code} | public | Track by ID (limited view unless owner/staff) |
| GET  | /api/notifications | citizen | List notifications + unread count |
| POST | /api/notifications/{id}/read | citizen | Mark one as read |
| POST | /api/notifications/read-all | citizen | Mark all as read |

## Staff (`/api/admin`, `/api/analytics`, `/api/reports`, `/api/ai`)
| Method | Path | Auth | Description |
|---|---|---|---|
| GET | /api/admin/dashboard | staff | Dashboard summary + charts |
| GET | /api/admin/complaints | staff | Search/filter/sort/page all complaints |
| GET | /api/admin/complaints/{id} | staff | Full detail + action log |
| PUT | /api/admin/complaints/{id}/status | staff | Change status |
| PUT | /api/admin/complaints/{id}/assign | staff | Assign an officer |
| PUT | /api/admin/complaints/{id}/priority | staff | Override AI priority (reason required) |
| POST | /api/admin/complaints/{id}/notes | staff | Add an internal note |
| POST | /api/admin/complaints/{id}/resolve | staff | Resolve with notes |
| GET/POST | /api/admin/officers | staff / admin-role | List / add staff accounts |
| GET | /api/analytics/overview\|categories\|areas\|priorities\|trends\|decision-support | staff | Analytics (from the database) |
| GET | /api/reports/complaints.csv?type=all\|resolved\|pending\|area\|category\|priority | staff | CSV export |
| POST | /api/ai/analyze/{id} | staff | Re-run AI analysis for one complaint |
| POST | /api/ai/chat | logged in | Ask the help assistant |

## Public
| Method | Path | Description |
|---|---|---|
| GET | /api/public/stats | Total / resolved / open counts for the home page |
