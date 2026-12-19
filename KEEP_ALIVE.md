# Health checks and scheduled requests

The Spring Boot application exposes `GET /health` without a login. It returns a small JSON response containing `status`, `uptimeSeconds`, and an ISO 8601 UTC `timestamp`. It reports that the web process is responding. It does not check database availability or query repositories.

## Deploy the endpoint

1. Run `./mvnw test` on macOS or Linux, or `.\mvnw.cmd test` in PowerShell. Tests use an in-memory H2 database.
2. Commit and push the changes to the GitHub branch connected to Render. Render rebuilds the Docker image from that branch.
3. Wait for the deploy to succeed. Open [the health endpoint](https://hazir-ho.onrender.com/health) and check for HTTP 200 and `"status":"UP"`.
4. The Docker image uses JVM tier 1 compilation to reduce startup compilation work. This can reduce throughput under sustained load. The connection pool is limited to five connections with one minimum idle connection. Open session in view is disabled because the current controllers return data without lazy relationships.

## Schedule with cron-job.org

1. Sign in at [cron-job.org](https://cron-job.org/). Create an account if needed.
2. Select **Create cronjob**. Enter `Hazir Ho health` as the title and `https://hazir-ho.onrender.com/health` as the URL.
3. Set the schedule to every 10 minutes, all hours and days. For a custom schedule select minutes `0, 10, 20, 30, 40, 50`, with all hours, days and months selected. The timezone can be `Asia/Kolkata`.
4. Use GET, no authentication or request body, a 30-second timeout, and leave redirects as failures. Enable failure and recovery notifications if desired. Save the job enabled.
5. Use **Test run** and confirm HTTP 200. Check execution history for subsequent successful runs. A cold start can exceed 30 seconds, so an initial timeout can occur while Render wakes. The next scheduled run retries the check after 10 minutes. cron-job.org does not offer a conditional immediate retry in this configuration.

The exact API payload is in [ops/cron-job.json](ops/cron-job.json). If using the API, send that file with `PUT https://api.cron-job.org/jobs`, `Content-Type: application/json`, and an `Authorization: Bearer <API key>` header. Obtain the key from cron-job.org Settings and keep it out of source control. If a create request times out, check the existing jobs before retrying to avoid duplicates.

## Hosting limits

The external scheduler runs independently of browser tabs. A ping every 10 minutes can prevent the 15-minute idle spin-down while it succeeds. An always-running service uses nearly all of Render's 750 free instance hours per workspace per month. Other free services share that allowance. Restarts, outages and scheduler failures can still cause cold starts. Check [Render's free limits](https://render.com/docs/free) and [cron-job.org's timeout guidance](https://cron-job.org/en/faq/) for current behavior.
