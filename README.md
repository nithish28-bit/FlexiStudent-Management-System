# FlexiStudent Management System
> **Dynamic Student Information & Response Management System**
> *Enterprise-grade Java Servlet Backend & Dynamic Form Processing Engine for Academic Institutions*

---

## 1. Project Overview & Objectives

**FlexiStudent Management System** is a dynamic academic response and student data collection platform designed to modernize university administrative workflows. Academic departments regularly require students to submit structured data—such as placement preferences, hostel room allocations, elective selections, internship clearance applications, and emergency contacts.

Traditional approaches rely on rigid, pre-compiled database tables or external spreadsheets that cause data fragmentation, lack role-based authorization, and expose sensitive institutional data.

### Key Objectives
- **Dynamic Runtime Form Engine:** Allow administrators to design, customize, validate, publish, and close multi-field information requests at runtime without code changes or database schema modifications.
- **Granular Academic Targeting:** Target information requests to specific academic departments (e.g., Computer Science, Mechanical) and year-of-study cohorts (1st through 4th Year).
- **Atomic Transactional Submissions:** Execute form responses and answers within strict database transactions, guaranteeing zero orphan rows and complete data integrity.
- **Verifiable Receipt Generation:** Issue tamper-evident, unique receipt identifiers (`RCP-YYYYMMDD-XXXX`) to students upon successful completion.
- **Audited Administrative Reporting & CSV Export:** Real-time fulfillment tracking (eligible, submitted, pending, completion rate) and RFC 4180 compliant CSV export featuring OWASP formula injection defenses and Unicode UTF-8 BOM encoding.
- **Layered Enterprise Security:** Server-side authentication, role-based access control (RBAC), CSRF token validation, BCrypt password hashing, and audit logging.

---

## 2. Architecture & Technology Stack

The project follows a clean, decoupled 3-tier enterprise architecture adhering to Object-Oriented Design (OOP) principles: Abstraction, Encapsulation, Inheritance, and Polymorphism.

```
┌─────────────────────────────────────────────────────────────┐
│                    Presentation Tier                        │
│   • Vite + TypeScript + Tailwind CSS (SPA Client)           │
│   • HTML5 / Responsive DOM & Modal Components               │
└──────────────────────────────┬──────────────────────────────┘
                               │ HTTP / JSON / REST
                               ▼
┌─────────────────────────────────────────────────────────────┐
│               Application & Middleware Tier                 │
│   • Apache Tomcat 10.1 (Jakarta EE 10 Servlet Container)    │
│   • Servlet Filters: CorsFilter, AuthFilter, CsrfFilter     │
│   • Controllers: Auth, Student, Request, Submission, Report │
│   • Services: Business Rules, Dynamic Engine, CSV Generator │
└──────────────────────────────┬──────────────────────────────┘
                               │ JDBC (PreparedStatements)
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                      Data Layer                             │
│   • MySQL 8 Community Server (InnoDB Engine)                │
│   • 7 Normalized Relational Tables + Audit Log Table        │
│   • Atomic Multi-Table Transactions (commit / rollback)     │
└─────────────────────────────────────────────────────────────┘
```

### Technology Matrix
| Layer | Technologies & Libraries | Version |
| :--- | :--- | :--- |
| **Java Platform** | OpenJDK | Java 21 LTS |
| **Servlet Specification** | Jakarta Servlet API | 6.0.0 (Jakarta EE 10) |
| **JSP & JSTL** | Jakarta JSP & GlassFish JSTL | 3.1.0 / 3.0.1 |
| **Database & Driver** | MySQL Community Server & MySQL Connector/J | 8.0+ / 8.3.0 |
| **JSON Serialization** | Jackson Databind & JSR310 Datatype | 2.17.1 |
| **Password Hashing** | jBCrypt & Argon2-JVM | 0.4 / 2.11 |
| **Logging** | SLF4J & Logback Classic | 2.0.13 / 1.5.6 |
| **Unit & Integration Tests** | JUnit 5 (Jupiter) & Mockito | 5.10.2 / 5.11.0 |
| **Build Automation** | Apache Maven & Maven Wrapper | 3.9+ |
| **Frontend Tooling** | Vite, TypeScript, Tailwind CSS | Vite 8+, TS 5.7+ |

---

## 3. Core Features

### 3.1 Administrator Features
- **Secure Authentication:** Administrator portal login with BCrypt credential validation.
- **Dynamic Form Builder:** Construct information requests with dynamic fields:
  - Supported field types: `TEXT`, `TEXTAREA`, `NUMBER`, `EMAIL`, `DATE`, `URL`, `SELECT`.
  - Field configurations: Label, placeholder, help text, required flag, display ordering, and selectable dropdown options.
- **Request Lifecycle Control:**
  - `Draft`: Add, edit, and reorder fields; hidden from students.
  - `Published`: Active for student responses; enforces deadlines.
  - `Closed`: Response collection locked; prevents student submissions.
- **Cohort Targeting:** Restrict requests to specific departments (`CSE`, `ECE`, `MECH`, `IT`, `EEE`, or `All`) and academic years (`1` to `4` or `All`).
- **Real-Time Fulfillment Reporting:**
  - Total eligible students, submitted count, pending count, and completion percentage.
  - Department-level fulfillment breakdowns.
  - Institutional summary across all requests.
- **RFC 4180 CSV Export:**
  - Download individual request responses with core student attributes and dynamic form answers.
  - Master CSV export containing all institutional submissions.
  - Automated spreadsheet formula injection sanitization (neutralizes leading `=`, `+`, `-`, `@`, `\t`, `\r`).
  - UTF-8 Byte Order Mark (`\uFEFF`) for seamless character rendering in Microsoft Excel.
- **Submission Verification:** Administrative review and approval of student submissions.

### 3.2 Student Features
- **Student Authentication & Profile:** Single sign-on with automatic academic profile hydration (register number, department, year, CGPA, section, mentor).
- **Targeted Dashboard:** View only published requests applicable to the student's department and academic year.
- **Dynamic Form Completion:** Client-side and server-side validated input forms.
- **Verifiable Receipt Issuance:** Instant generation of official receipt numbers (`RCP-YYYYMMDD-XXXX`).
- **Duplicate Prevention:** Prevents accidental or intentional multiple completed submissions.
- **Submission History:** Access past completed submissions and receipt lookup.

---

## 4. Project Structure

```
FlexiStudent-Management-System/
├── config/
│   ├── db.properties.example       # Database template configuration
│   └── db.properties               # Local DB credentials (git-ignored)
├── database/
│   ├── schema.sql                  # MySQL DDL for the 7 tables + constraints
│   └── seed_demo.sql               # Seed data for demo users, requests, fields
├── src/
│   ├── main/
│   │   ├── java/com/flexistudent/
│   │   │   ├── dao/                # JDBC Data Access Objects (PreparedStatements)
│   │   │   ├── dto/                # Safe API Data Transfer Objects (No passwords)
│   │   │   ├── exception/          # Custom exceptions (Auth, Validation, Business)
│   │   │   ├── filter/             # Jakarta Servlet Filters (Cors, Auth, Csrf)
│   │   │   ├── model/              # OOP Domain Models & Enums
│   │   │   ├── service/            # Business logic, form engine, reporting, CSV
│   │   │   ├── servlet/            # Jakarta Servlets / REST Controllers
│   │   │   └── util/               # DBConnection, PasswordUtil, CsvUtil, JsonUtil
│   │   ├── resources/
│   │   │   └── logback.xml         # SLF4J / Logback logging configuration
│   │   └── webapp/
│   │       └── WEB-INF/
│   │           └── web.xml         # Servlet & Filter deployment descriptor
│   ├── test/
│   │   └── java/com/flexistudent/  # 122 Unit, Integration, & E2E Tests
│   │       ├── dao/                # Live MySQL DAO integration tests
│   │       ├── dto/                # DTO serialization tests
│   │       ├── e2e/                # End-to-End workflow integration suite
│   │       ├── filter/             # Filter security & whitelist tests
│   │       ├── model/              # Model hierarchy & validation tests
│   │       ├── service/            # Service logic & business rule tests
│   │       ├── servlet/            # Controller routing & HTTP status tests
│   │       └── util/               # CSV, DB, and Password hashing tests
│   ├── app.ts                      # Frontend application controller & router
│   ├── index.css                   # Core design system & layout styling
│   ├── data/                       # Local store & frontend state management
│   ├── ui/                         # UI components (modal, toast, icons)
│   └── views/                      # Interactive frontend views
├── pom.xml                         # Maven build file (WAR packaging)
├── package.json                    # Frontend dependencies & scripts
├── tsconfig.json                   # TypeScript compiler configuration
├── vite.config.ts                  # Vite build & bundler configuration
└── README.md                       # Comprehensive system documentation
```

---

## 5. Database Setup & Schema

The database architecture consists of 7 normalized tables ensuring integrity, scalability, and foreign key cascading.

### Schema Architecture (`database/schema.sql`)
1. **`app_users`**: Base credentials and user accounts.
2. **`admins`**: Administrator designations and permissions (`user_id` FK).
3. **`students`**: Student academic profiles, register number, department, year, CGPA (`user_id` FK).
4. **`information_requests`**: Form envelopes, targeting, categories, deadlines, status (`created_by` FK).
5. **`dynamic_fields`**: Form fields, types, options JSON, validation rules (`request_id` FK CASCADE).
6. **`student_submissions`**: Student submission envelopes, status, receipts (`request_id` and `student_id` FKs).
7. **`student_submission_answers`**: Granular answers per dynamic field (`submission_id` and `field_id` FKs CASCADE).
8. **`audit_logs`**: System activity audit trail.

### Step-by-Step MySQL Setup
1. Open MySQL command line client or Workbench:
   ```bash
   mysql -u root -p
   ```
2. Create the database:
   ```sql
   CREATE DATABASE IF NOT EXISTS dynamic_student_db
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```
3. Execute the schema script:
   ```bash
   mysql -u root -p dynamic_student_db < database/schema.sql
   ```
4. Populate demo records:
   ```bash
   mysql -u root -p dynamic_student_db < database/seed_demo.sql
   ```

---

## 6. Runtime Database Configuration

The application uses [`DBConnection.java`](file:///c:/Users/NITHISH%20V/Documents/java%20project/FlexiStudent-Management-System/src/main/java/com/flexistudent/util/DBConnection.java) to load credentials dynamically. It inspects configuration sources in the following strict order of precedence:

1. **Operating System Environment Variables:**
   - `DB_URL`: JDBC URL (e.g., `jdbc:mysql://localhost:3306/dynamic_student_db?useSSL=false&allowPublicKeyRetrieval=true`)
   - `DB_USERNAME` (or `DB_USER`): Database user (e.g., `root`)
   - `DB_PASSWORD`: Database password
   - `DB_DRIVER`: Optional (defaults to `com.mysql.cj.jdbc.Driver`)
2. **External Configuration File (`config/db.properties`):**
   Copy `config/db.properties.example` to `config/db.properties`:
   ```properties
   db.url=jdbc:mysql://localhost:3306/dynamic_student_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8
   db.username=root
   db.password=YOUR_LOCAL_PASSWORD
   db.driver=com.mysql.cj.jdbc.Driver
   ```
   > **Security Note:** `config/db.properties` is registered in `.gitignore` and must never be committed to source control.
3. **Classpath Resource (`src/main/resources/db.properties`):** Fallback packaged file.
4. **Default Local Fallback:** `jdbc:mysql://localhost:3306/dynamic_student_db` with user `root` and empty password.

---

## 7. Demo Accounts & Credentials

The seed script (`database/seed_demo.sql`) configures standard academic demo accounts using BCrypt password hashing:

| Role | Username | Email | Plaintext Password | Department & Scope |
| :--- | :--- | :--- | :--- | :--- |
| **Administrator** | `admin` | `admin@college.edu` | `admin123` | Institutional / All Departments |
| **Student (4th Yr)**| `21cs001`| `aarav.sharma@college.edu` | `student123` | Computer Science (CSE), Year 4 |
| **Student (4th Yr)**| `21cs015`| `ananya.iyer@college.edu` | `student123` | Computer Science (CSE), Year 4 |
| **Student (4th Yr)**| `21ec008`| `rohan.verma@college.edu` | `student123` | Electronics (ECE), Year 4 |
| **Student (3rd Yr)**| `22me022`| `priya.patel@college.edu` | `student123` | Mechanical (MECH), Year 3 |
| **Student (3rd Yr)**| `22cs045`| `vikram.singh@college.edu`| `student123` | Computer Science (CSE), Year 3 |
| **Student (2nd Yr)**| `23it012`| `sneha.k@college.edu` | `student123` | Information Tech (IT), Year 2 |
| **Student (2nd Yr)**| `23ee005`| `aditya.nair@college.edu` | `student123` | Electrical (EEE), Year 2 |
| **Student (1st Yr)**| `24cs089`| `meera.reddy@college.edu` | `student123` | Computer Science (CSE), Year 1 |

---

## 8. Backend Build & Test Verification

The project includes the Maven Wrapper (`mvnw` / `mvnw.cmd`) for reliable builds.

### Run All 122 Tests
```powershell
.\mvnw.cmd clean test
```
*Expected Result:*
```
[INFO] Tests run: 122, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### Build the WAR Deployment Package
```powershell
.\mvnw.cmd clean package
```
*Output Artifact:* `target/flexistudent.war`

---

## 9. Frontend Setup & Build Verification

The frontend client is built with Vite, TypeScript, and Tailwind CSS.

### Install Dependencies
```powershell
npm install
```

### Run Type Checking & Linter
```powershell
npm run lint
```
*Executes `tsc --noEmit` and returns 0 errors.*

### Build Production Static Bundle
```powershell
npm run build
```
*Produces production-optimized static assets in the `dist/` directory.*

### Run Vite Development Server
```powershell
npm run dev
```
*Starts local development server at `http://localhost:5173/` with hot reloading.*

---

## 10. API Specification Reference

All backend servlets are mapped under `/api/*` (or `/flexistudent/api/*` in Tomcat).

### Authentication & Session (`/api/auth/*`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public | Authenticates credentials; establishes session; returns `UserDto`. |
| `POST` | `/api/auth/logout` | Authenticated | Invalidates current HTTP session. |
| `GET` | `/api/auth/session` | Authenticated | Returns current user session details. |
| `GET` | `/api/auth/csrf` | Authenticated | Returns active CSRF token. |

### Health Endpoint (`/api/health`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public | Live database connectivity health check. |

### Information Requests (`/api/requests/*`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/requests` | Authenticated | Lists requests. Admins view all; students view applicable published. |
| `GET` | `/api/requests?id={id}` | Authenticated | Retrieves single request with dynamic fields. |
| `POST` | `/api/requests` | Admin | Creates a new request with dynamic fields in `Draft` status. |
| `PUT` | `/api/requests?id={id}` | Admin | Updates a draft request and its dynamic fields. |
| `POST` | `/api/requests?action=publish&id={id}` | Admin | Publishes a draft request to students. |
| `POST` | `/api/requests?action=close&id={id}` | Admin | Closes an active request. |
| `DELETE`| `/api/requests?id={id}` | Admin | Deletes request and cascades to dynamic fields. |

### Student Submissions (`/api/submissions/*`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/submissions` | Student / Admin | Submits validated responses; returns `RCP-` receipt ID. |
| `GET` | `/api/submissions?requestId={id}` | Admin | Lists all submissions for a request. |
| `GET` | `/api/submissions?studentId={id}` | Owner / Admin | Lists submissions for a student. |
| `GET` | `/api/submissions?receiptId={id}` | Owner / Admin | Retrieves submission by verifiable receipt ID. |
| `POST` | `/api/submissions?action=verify&id={id}` | Admin | Verifies a student submission. |

### Reporting & CSV Export (`/api/reports/*`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/reports?requestId={id}` | Admin | Detailed request fulfillment report & department summaries. |
| `GET` | `/api/reports` | Admin | College-wide institutional compliance summary. |
| `GET` | `/api/reports/csv?requestId={id}` | Admin | Streams downloadable RFC 4180 CSV with dynamic field answers. |
| `GET` | `/api/reports/csv` | Admin | Streams college-wide master submissions CSV document. |

### Student Profile & Directory (`/api/students/*`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/students/profile` | Student | Retrieves authorized student profile. |
| `PUT` | `/api/students/profile` | Student | Updates student contact information. |
| `GET` | `/api/students/directory` | Admin | Lists student directory by department. |

---

## 11. Apache Tomcat 10.1 Deployment (Windows)

> **Important Deployment Context:**
> The backend relies on **Jakarta Servlet 6.0** (part of **Jakarta EE 10**). It requires **Apache Tomcat 10.1.x** (or Tomcat 11). Do not deploy on Tomcat 9 or earlier, which use the older `javax.servlet` namespace.

### Step-by-Step Manual Deployment on Windows
1. **Prerequisites:**
   - Install Java 21 LTS: verify using `java -version`.
   - Install MySQL 8: verify database `dynamic_student_db` is running.
2. **Download & Install Tomcat 10.1:**
   - Download the 64-bit Windows zip or installer from the official Apache Tomcat site (`https://tomcat.apache.org/download-10.cgi`).
   - Extract to `C:\apache-tomcat-10.1.x` (or your preferred directory).
   - Set environment variable: `CATALINA_HOME=C:\apache-tomcat-10.1.x`.
3. **Configure Database Credentials for Tomcat:**
   Either:
   - Set system environment variables:
     ```powershell
     [System.Environment]::SetEnvironmentVariable('DB_URL', 'jdbc:mysql://localhost:3306/dynamic_student_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8', 'Machine')
     [System.Environment]::SetEnvironmentVariable('DB_USER', 'root', 'Machine')
     [System.Environment]::SetEnvironmentVariable('DB_PASSWORD', 'YOUR_MYSQL_PASSWORD', 'Machine')
     ```
   - Or place `db.properties` in `%CATALINA_HOME%\bin\config\db.properties`.
4. **Deploy the WAR File:**
   - Build the WAR:
     ```powershell
     .\mvnw.cmd clean package
     ```
   - Copy `target/flexistudent.war` into `%CATALINA_HOME%\webapps\`:
     ```powershell
     Copy-Item "target\flexistudent.war" "$env:CATALINA_HOME\webapps\flexistudent.war"
     ```
5. **Start Tomcat:**
   ```powershell
   & "$env:CATALINA_HOME\bin\startup.bat"
   ```
6. **Verify Live Deployment:**
   - Test Health API: Open `http://localhost:8080/flexistudent/api/health` in a browser.
     *Expected JSON:*
     ```json
     {
       "status": "UP",
       "database": "CONNECTED",
       "databaseProduct": "MySQL",
       "uptime": "..."
     }
     ```

### Frontend Integration Options
- **Option A (Separate Vite Dev Server - Recommended for Development):**
  Run `npm run dev` in the project root. The frontend runs at `http://localhost:5173/` and communicates with the backend servlets at `http://localhost:8080/flexistudent/api/*` via the built-in CORS filter.
- **Option B (Bundled in WAR - Production Deployment):**
  1. Build the frontend: `npm run build`
  2. Copy `dist/*` into `src/main/webapp/`:
     ```powershell
     Copy-Item -Recurse "dist\*" "src\main\webapp\"
     ```
  3. Rebuild the WAR: `.\mvnw.cmd package -DskipTests`
  4. Redeploy `target/flexistudent.war` to Tomcat. Both frontend and backend will be served from `http://localhost:8080/flexistudent/`.

---

## 12. Troubleshooting & FAQ

| Issue | Root Cause | Solution |
| :--- | :--- | :--- |
| `java.lang.ClassNotFoundException: jakarta.servlet.Servlet` | Deploying on Tomcat 9 or earlier | Upgrade to **Apache Tomcat 10.1+** (supporting `jakarta.*` packages). |
| `CommunicationsException: Communications link failure` | MySQL service stopped or wrong port | Ensure MySQL service is running on port 3306. Verify credentials in `config/db.properties`. |
| `HTTP 403 Forbidden` on `/api/reports` or `/api/requests` | Logged in with Student role | Log in with administrator account (`admin` / `admin123`). |
| `HTTP 401 Unauthorized` on API call | Missing or expired HTTP session | Send POST to `/api/auth/login` to establish authenticated session cookie. |
| CSV export formulas appearing with `'` | OWASP Formula Injection Defense | By design: cells beginning with `=`, `+`, `-`, `@`, `\t`, `\r` are prefixed with `'` to prevent malicious macro execution in spreadsheets. |
| International characters scrambled in Excel | Missing Byte Order Mark | Resolved: all exports include the UTF-8 BOM (`\uFEFF`) automatically. |

---

## 13. License & Academic Integrity
Developed as part of the University Academic Response & Dynamic Form Management Platform evaluation.
All rights reserved &copy; 2026.
