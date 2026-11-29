# TeamSync — Student Group Project Management System

TeamSync is a full-stack web application designed for student teams to coordinate academic group projects, distribute tasks, track deadlines, submit work evidence, review deliverables, and monitor overall project progress.

## Features

- **JWT Authentication & Security**: Registration, login, BCrypt password hashing, stateless JWT authentication, and server-side role-based access control.
- **Role-Based Access Control (Project-Scoped)**:
  - **Project Owner**: Create/edit/archive/delete projects, add/remove members, change member roles, create/edit/delete/assign tasks, and review submissions.
  - **Reviewer / Authorised Team Member**: Create/edit tasks, inspect submitted evidence, approve submissions, or request revisions with feedback.
  - **Student / Team Member**: View project tasks, update assigned task progress, record blockers, submit/edit evidence, and address revision requests.
- **Main Dashboard**: Real-time totals (projects, tasks, completed, pending, overdue, blocked), status distribution bar, per-project progress bars, upcoming deadlines, and recent activity timeline.
- **Task Lifecycle & UML Statechart Support**: Supports `TO_DO`, `ASSIGNED`, `IN_PROGRESS`, `SUBMITTED_FOR_REVIEW`, `UNDER_REVIEW`, `REVISION_REQUESTED`, `APPROVED`, `DONE`, and `CANCELLED` transitions, plus blocker explanations and multi-criteria filtering (status, assignee, priority, overdue, blocked, due date, search).
- **Evidence & Review Workflow**: Students submit descriptions and supporting URLs; reviewers approve or request changes with comments; students revise and resubmit until approved.
- **Activity History & In-App Notifications**: Auditable timestamped project activity feed and notifications for task assignments, evidence submissions, review decisions, team additions, and approaching deadlines.
- **Profile & Password Management**: Update personal/academic details (course, semester, department) and securely change password.

## Technology Stack

- **Frontend**: AngularJS 1.8.3 (`angular`, `angular-route`), HTML5, CSS3, JavaScript, Bootstrap 5.3, Bootstrap Icons
- **Backend**: Java 21, Spring Boot 3.3.5 (Spring Web, Spring Data JPA, Spring Security, Bean Validation), JWT (`jjwt 0.12.6`), Maven
- **Database**: MySQL 8.x (with Hibernate / JPA)

## Folder Structure

```text
TeamSync/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/teamsync/
│       │   │   ├── TeamSyncApplication.java
│       │   │   ├── config/
│       │   │   ├── controller/
│       │   │   ├── dto/
│       │   │   ├── entity/
│       │   │   ├── exception/
│       │   │   ├── repository/
│       │   │   ├── security/
│       │   │   ├── service/
│       │   │   └── util/
│       │   └── resources/
│       │       └── application.properties
│       └── test/
│           ├── java/com/teamsync/
│           │   └── TeamSyncIntegrationTest.java
│           └── resources/
│               └── application-test.properties
├── database/
│   └── teamsync_schema.sql
├── frontend/
│   ├── index.html
│   ├── css/
│   │   └── style.css
│   ├── js/
│   │   ├── app.js
│   │   ├── controllers/
│   │   ├── directives/
│   │   └── services/
│   ├── views/
│   └── assets/
└── README.md
```

## Prerequisites

- **Java JDK 21** (`java -version`)
- **Apache Maven 3.9+** (`mvn -version`)
- **MySQL Server 8.x** (`/usr/local/mysql/bin/mysql --version`)
- **Python 3** (or any static HTTP server such as Node `http-server` / VS Code Live Server) to serve the frontend

## MySQL Database Setup

1. Ensure your MySQL 8.x server is running on `localhost:3306`.
2. Run the SQL creation script to create `teamsync_db` and all 8 tables (`users`, `projects`, `memberships`, `tasks`, `evidence`, `reviews`, `activity_history`, `notifications`):

```bash
/usr/local/mysql/bin/mysql -u root -p < database/teamsync_schema.sql
```

3. Configure your MySQL username and password using environment variables (recommended) or directly in `backend/src/main/resources/application.properties`:

```bash
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
```

## Backend Installation and Execution

Run the automated test suite:

```bash
cd backend
mvn test
```

Start the Spring Boot REST API server (default port `8080`):

```bash
cd backend
DB_USERNAME=root DB_PASSWORD=your_mysql_password mvn spring-boot:run
```

Verify the backend health endpoint:

```bash
curl http://localhost:8080/api/health
```

## Frontend Execution

Serve the `frontend/` folder as a standalone static web app (separate from the backend) on port `5500`:

```bash
cd frontend
python3 -m http.server 5500
```

## Default Application URL

- **Frontend Web App**: `http://localhost:5500`
- **Backend REST API**: `http://localhost:8080/api`

## API Overview

| Module | Method & Endpoint | Description |
| --- | --- | --- |
| Auth | `POST /api/auth/register` | Register a new user account |
| Auth | `POST /api/auth/login` | Authenticate user and return JWT |
| Users | `GET /api/users/me`, `PUT /api/users/me`, `PUT /api/users/me/password` | View/update profile and change password |
| Projects | `POST /api/projects`, `GET /api/projects`, `GET /api/projects/{id}`, `PUT /api/projects/{id}`, `DELETE /api/projects/{id}` | Project CRUD & archiving |
| Membership | `POST /api/projects/{id}/members`, `GET /api/projects/{id}/members`, `PATCH /api/projects/{id}/members/{userId}`, `DELETE /api/projects/{id}/members/{userId}` | Team membership & role management |
| Tasks | `POST /api/tasks`, `GET /api/tasks`, `GET /api/tasks/{id}`, `PUT /api/tasks/{id}`, `DELETE /api/tasks/{id}`, `PATCH /api/tasks/{id}/status` | Task CRUD, filtering, statechart transitions & blockers |
| Evidence | `POST /api/tasks/{id}/evidence`, `GET /api/tasks/{id}/evidence`, `PUT /api/evidence/{id}` | Submit and edit work evidence |
| Reviews | `POST /api/evidence/{id}/reviews`, `GET /api/evidence/{id}/reviews` | Approve submissions or request revisions |
| Dashboard | `GET /api/dashboard` | Summary statistics, project progress, deadlines, recent activity |
| Activity | `GET /api/projects/{id}/activities` | Project audit history |
| Notifications | `GET /api/notifications`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/read-all` | In-app notifications |

## Troubleshooting

- **MySQL Access Denied (`ERROR 1045`)**: Verify `DB_USERNAME` and `DB_PASSWORD` match your local MySQL server credentials.
- **CORS Errors in Browser**: Ensure you open the frontend at `http://localhost:5500` (or `http://127.0.0.1:5500`, `http://localhost:3000`, `http://localhost:8000`), which are permitted in `teamsync.cors.allowed-origins`.
- **Port Already in Use**: Stop any process listening on `8080` or `5500` or change `server.port` in `application.properties` (and `API_BASE_URL` in `frontend/js/app.js`).
