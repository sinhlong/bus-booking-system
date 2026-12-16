# Free deployment – Bus Booking Management System

| Part | Service | Cost |
|---|---|---|
| Database (MySQL) | Aiven (or TiDB Cloud) free plan | free |
| Backend (Spring Boot, this repo, branch `midterm-fixes`) | Render.com free web service | free (sleeps when idle) |
| Website (Vue, branch `frontend`) | Vercel | free |

Do the steps in this order: **database → backend → website → update CORS**.

## 1. Database (Aiven free MySQL)
1. Sign up at https://aiven.io and create a **MySQL** service on the **Free** plan.
2. When it is running, copy **Host**, **Port**, **User** (usually `avnadmin`) and **Password**.
3. Load the tables and data: in DataGrip / MySQL Workbench, connect with those details (SSL required)
   and run `database/bus_bmg_v2_full.sql` from the project folder (it creates the `bus_bmg` database).

## 2. Backend (Render)
1. Sign in at https://render.com with GitHub → **New → Web Service** → repo `bus-booking-system`.
2. Branch: `midterm-fixes` · Runtime/Language: **Docker** · Instance type: **Free**.
3. Environment variables:
   - `DB_URL` = `jdbc:mysql://HOST:PORT/bus_bmg?sslMode=REQUIRED`
   - `DB_USERNAME` = the Aiven user
   - `DB_PASSWORD` = the Aiven password
   - `JWT_SECRET` = a long random text (at least 32 characters)
   - `CORS_ORIGINS` = `http://localhost:3000` for now (step 4 adds the Vercel address)
4. Deploy. When it says *Live*, the API address looks like `https://bus-booking-api-xxxx.onrender.com`.
   Test: open `https://…onrender.com/api/auth/login` – a 405/403 error page means the server is up.

## 3. Website (Vercel)
1. Sign in at https://vercel.com with GitHub → **Add New → Project** → repo `bus-booking-system`.
2. Choose branch `frontend` (Settings → Git → Production Branch = `frontend`). Framework: **Vite**.
3. Environment variable: `VITE_API_URL` = the Render address from step 2 (no `/` at the end).
4. Deploy. The website address looks like `https://bus-booking-system-xxxx.vercel.app`.

## 4. Allow the website to call the API
On Render → your service → Environment: set
`CORS_ORIGINS` = `https://bus-booking-system-xxxx.vercel.app,http://localhost:3000` → Save (it redeploys).

## Notes
- Your PC can be off: everything runs on the services above.
- Free Render sleeps after ~15 minutes without visitors; the first request then takes ~30–60 s.
  Open the link a minute before showing it.
- Never put passwords in the code – only in the service settings.
