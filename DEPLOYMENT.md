# StridePulse Cloud Deployment Guide

This guide describes how to deploy **StridePulse RunSafe** with the frontend on **Vercel** and the backend + MySQL on **Render**, **Railway**, or **Docker**.

---

## 1. Deploy the Backend & Database

Since Vercel only hosts frontend / serverless JS, the Java 21 Spring Boot backend + MySQL database should be deployed to a container host.

### Option A: Railway (Fastest)
1. Go to [railway.app](https://railway.app/) and create a new project.
2. Add a **MySQL** database service.
3. Add a **GitHub Repo** service connected to this repository:
   - Root directory: `/`
   - Dockerfile path: `backend/Dockerfile`
4. Set Environment Variables in Railway:
   - `DB_HOST`: `${{MySQL.MYSQLHOST}}`
   - `DB_PORT`: `${{MySQL.MYSQLPORT}}`
   - `DB_NAME`: `${{MySQL.MYSQLDATABASE}}`
   - `DB_USERNAME`: `${{MySQL.MYSQLUSER}}`
   - `DB_PASSWORD`: `${{MySQL.MYSQLPASSWORD}}`
   - `JWT_SECRET`: *(32+ char secure secret)*
   - `ADMIN_EMAIL`: `admin@stridepulse.local`
   - `ADMIN_PASSWORD`: *(strong password)*
   - `ADMIN_FULL_NAME`: `Race Administrator`
   - `APP_CORS_ALLOWED_ORIGINS`: `https://<YOUR_VERCEL_APP>.vercel.app`
5. Note your public Railway backend URL (e.g. `https://stridepulse-backend.up.railway.app`).

### Option B: Render
1. Create a **MySQL / PostgreSQL** instance or connect to an external MySQL 8 DB (e.g. Aiven / PlanetScale).
2. Create a new **Web Service** on [render.com](https://render.com/) pointing to your repo.
3. Select **Docker** environment using `backend/Dockerfile`.
4. Configure the environment variables (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, etc.).

---

## 2. Deploy the Frontend to Vercel

1. In [frontend/vercel.json](file:///C:/Users/user/OneDrive/Desktop/mi/frontend/vercel.json), replace `YOUR_BACKEND_URL` with your live backend domain:
   ```json
   "rewrites": [
     {
       "source": "/api/(.*)",
       "destination": "https://<your-backend-service-url>/api/$1"
     }
   ]
   ```
2. In your terminal:
   ```powershell
   cd C:\Users\user\OneDrive\Desktop\mi\frontend
   npx vercel
   ```
   *(Or push this project to GitHub, go to [vercel.com/new](https://vercel.com/new), select the repo, set **Root Directory** to `frontend`, and deploy).*

---

## 3. Local Docker Testing (Optional)

To test the containerized backend + MySQL locally before pushing:
```powershell
docker compose up --build
```
Your backend will run on `http://localhost:8080` with a fresh MySQL 8 container.
