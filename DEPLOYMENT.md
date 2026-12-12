# Free deployment: Render + Neon

This guide deploys the Spring Boot app as a Docker web service on Render and uses Neon for managed PostgreSQL. The app still defaults to local MySQL when the hosting variables are not set.

## 1. Put the code on GitHub

Render deploys from a Git repository.

1. This project already has a GitHub remote named `origin` and uses branch `main`. Open that repository in GitHub and make sure it is private. If you prefer a new private repository, create it first and change `origin` as shown below.
2. In this project folder, open PowerShell and run:

   ```powershell
   git add .
   git commit -m "Prepare app for deployment"
   git branch -M main
   git push -u origin main
   ```

   To use a newly created repository instead, first run `git remote set-url origin https://github.com/YOUR_GITHUB_NAME/attendance-system.git`.
3. Refresh the repository page and confirm that `Dockerfile` and `pom.xml` are present. Do not commit passwords or database connection strings.

## 2. Create the free PostgreSQL database

1. Create a Neon account at [neon.com](https://neon.com/) and create a project.
2. Choose a nearby region and the free plan.
3. In the project dashboard, open **Connect** and note the host, database name, username, and password. Keep the password private.
4. Form the JDBC URL from the displayed host and database name:

   ```text
   jdbc:postgresql://HOST/DATABASE?sslmode=require
   ```

   Replace `HOST` and `DATABASE` with the values Neon shows. Do not include the username or password in this URL; those go in separate Render variables.

## 3. Create the Render web service

1. Sign in to [Render](https://render.com/) and choose **New → Web Service**.
2. Connect GitHub, authorize Render to access the new repository, and select `attendance-system` on branch `main`.
3. Set the service name (for example `hazir-ho`), choose a nearby region, and select the **Free** instance type.
4. Set **Language/Runtime** to **Docker** (Render should detect the repository's Dockerfile). Leave the Dockerfile path as `./Dockerfile` and the root directory blank.
5. Under **Environment Variables**, add:

   | Key | Value |
   | --- | --- |
   | `DATABASE_URL` | `jdbc:postgresql://HOST/DATABASE?sslmode=require` |
   | `DB_USERNAME` | Neon username |
   | `DB_PASSWORD` | Neon password |

   Render supplies `PORT` automatically. Do not publish these values in the repository or share screenshots containing the password.
6. Choose **Create Web Service**. The first Docker build can take several minutes. Follow the **Logs** tab until Render reports the service is live.

## 4. Open and check the app

1. In the Render service page, open the `onrender.com` URL shown near the top.
2. Register a test account, sign in, mark attendance, then open attendance history.
3. If the page does not load, check Render **Logs** first. A database authentication/connection error usually means one of the three environment variables is incorrect. Correct it under **Environment → Environment Variables**, save, and redeploy.

## 5. Future updates

After connecting GitHub, Render can deploy new commits from `main` automatically. Make changes locally, then run `git add .`, `git commit -m "Describe change"`, and `git push`. Watch the Render deploy logs after each push.

## Free-plan limits

Render pauses free web services after 15 minutes without traffic, so the first visit after a pause may take about a minute. Neon Free has monthly compute and storage limits. These plans are intended for prototypes and personal demos; do not use them for important employee records without a paid plan, backups, and appropriate access controls. See [Render's free-plan limits](https://render.com/docs/free) and [Neon's plan details](https://neon.com/docs/introduction/plans).
