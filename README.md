# CodeArena — Online Coding & Programming Assessment Platform

Full-stack coding assessment platform with a **React + TypeScript + Monaco Editor** frontend, **Java 21 + Spring Boot 3** backend, **MySQL 8** database, and a **multi-language automated judge** supporting:
- **Java**
- **Python 3**
- **Node.js (JavaScript)**
- **C++ 17**
- **C# (.NET 8)**
- **PHP 8**

## Quick Start (Docker Compose — Recommended for All 6 Languages + MySQL 8)
```bash
cd codearena
docker compose up --build
```
- Frontend: http://localhost:5173
- Backend API: http://localhost:8080

## Running Locally (Without Docker)
1. **Backend**:
   - With MySQL 8 running on `localhost:3306` (`root`/`root` or via `MYSQL_*` env vars):
     ```powershell
     cd codearena/backend
     .\mvnw.cmd spring-boot:run
     ```
   - Or without local MySQL (uses H2 in `MODE=MySQL` for instant dev):
     ```powershell
     cd codearena/backend
     .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local-h2"
     ```
2. **Frontend**:
   ```powershell
   cd codearena/frontend
   npm install
   npm run dev
   ```

## Demo Credentials
- **Participant**: `coder` / `coder123`
- **Admin**: `admin` / `admin123`
