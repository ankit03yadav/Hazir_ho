# Hazir Ho deployment

The frontend is a static Netlify site. The Core Java API runs in a Docker container on Railway, and PostgreSQL data stays in Neon.

## Backend

Railway builds the repository's `Dockerfile` from the `main` branch. The Java server reads `PORT`, `DATABASE_URL`, `DB_USERNAME`, and `DB_PASSWORD` from environment variables. Keep database credentials in Railway variables. The app creates the existing `employees` and `attendance` tables if they are missing and adds indexes for email lookup and per-employee attendance dates.

## Frontend

Netlify publishes `src/main/resources/static`. Its `/api/*` rewrite forwards API calls to the Railway service. The repository's `netlify.toml` contains the current backend URL.

## Local build

Use Java 21 or newer and Maven. Run `mvn -DskipTests package`, then start the shaded application jar with the same four environment variables used by Railway. The default port is 8080. The default local database URL points to MySQL at `localhost:3306/employee_attendance_db`.

## Query costs

Employee lookup uses the `employees(email)` index. Attendance history uses `(employee_id, attendance_date)`. Monthly attendance reads only the selected month, then creates one response row per calendar day. Its work is proportional to the matching records and days in that month, rather than all of that employee's history.

Railway Free services sleep when idle and wake on a request. Its current plan includes $5 of monthly usage credit, and a service can stop after using that credit. Check the Railway usage page before relying on it for continuous availability.
