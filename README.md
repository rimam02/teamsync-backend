cat > README.md <<'EOF'
# TeamSync Backend

TeamSync is a Student Group Project Management System.

This repository contains the backend REST API developed using Java and Maven.

## Technologies Used
- Java
- Maven
- MySQL
- REST API

## Project Structure
- src/ - Backend source code
- database/ - Database schema and SQL files
- pom.xml - Maven dependencies and configuration
- .gitignore - Git ignored files

## Database Setup

1. Install and start MySQL.
2. Open MySQL.
3. Execute the database schema:

   SOURCE database/teamsync_schema.sql;

4. Configure database credentials in the application configuration.

## Backend Server

Backend API:
http://localhost:8080/api

## Main API Modules
- Authentication
- Users
- Projects
- Membership
- Tasks
- Evidence
- Reviews
- Dashboard
- Activity History
- Notifications

## Running the Project

Run the following command:

mvn spring-boot:run

## Developer
Rima Maji
EOF