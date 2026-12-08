# Viva preparation — SmartWaste AI

**What is the project?**
A web application where citizens report waste-management problems (with a photo), track the complaint by ID,
and city staff review, assign, and resolve them, supported by an automatic category/priority analysis and
database-driven analytics.

**Why did you choose this project?**
Waste complaints are usually reported by phone or in person, are hard to track, and are not prioritised
consistently. A shared system with a visible status and an ID solves that, and it is a good fit for a database
+ web project at this stage.

**What problem does it solve?**
It replaces informal, hard-to-track complaint reporting with a system that gives citizens a complaint ID,
a visible status, and gives staff a queue they can filter, assign, and prioritise.

**Why Java? Why Spring Boot? What is JDBC? Why MySQL?**
Java and Spring Boot give a structured, well-documented way to build a REST backend with dependency
injection and clear layering (controller → service → repository). Spring JDBC (JdbcTemplate) talks to the
database with plain SQL and prepared statements, which is easy to explain and safe from SQL injection.
MySQL is a widely used relational database that fits the clearly relational data here (users, complaints,
history, all connected by foreign keys).

**What is AI used for?**
Analysing the complaint text to suggest a category, a priority (Low/Medium/High/Critical), a short summary
and a suggested action for staff. It is advisory only — staff make the final decision and can change the
priority. When no AI service is configured, a transparent, clearly labelled rule-based fallback is used
instead, so the feature always works and is never presented as something it is not.

**How does complaint classification / priority prediction work?**
An AI model (when configured) or a keyword-based fallback looks at the title, description and location.
The fallback counts matches against category keyword lists and adds points for risk factors (sensitive
locations like schools, urgency words, duration, scale) to reach a priority level. Every result records
which method produced it.

**How does the user track complaints?**
By complaint ID, on the Track complaint page — no login required. The owner and staff also see the full
detail (description, address, notes); everyone else sees a limited public view.

**What is the role of the administrator?**
Review new complaints, assign them to officers, change status as work happens, override the AI priority
when needed (with a reason), add notes, and resolve complaints with notes. Every action is logged.

**What are the database tables?**
users, admins, complaints, complaint_ai_analysis, complaint_status_history, admin_actions, notifications.
See docs/er-diagram.md.

**How is security handled?**
Passwords are hashed with BCrypt (never stored in plain text). All SQL uses prepared statements ("?"
placeholders). Sessions are server-side; state-changing requests need a custom header as a CSRF guard.
Uploaded images are checked for extension, declared content type and real file signature, stored under a
random name, and served from one folder. Login attempts are rate-limited. Error messages shown to users
never include stack traces.

**What is the future scope?**
Computer-vision waste recognition from the photo, SMS/email notifications, a mobile app, IoT bin sensors,
route optimisation for collection vehicles, and multilingual support.
