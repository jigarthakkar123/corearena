# Deploying CodeArena (Netlify + Render + Cloud MySQL)

## 1. Cloud MySQL Database (Persistent + Real-Time Student History)
Render does not host managed MySQL natively, so provision a free/managed **MySQL 8** database on **Aiven**, **TiDB Cloud**, **Railway**, or **AWS RDS**, and note:
- `MYSQL_HOST`
- `MYSQL_PORT` (usually `3306` or provider port)
- `MYSQL_DB` (e.g. `codearena`)
- `MYSQL_USER`
- `MYSQL_PASSWORD`

Student submission history is stored in MySQL (`submissions` table) and streamed live to connected browsers over **Server-Sent Events (`/api/submissions/stream`)**.

---

## 2. Deploy Backend on Render
1. Push the `codearena/` folder to a GitHub repository.
2. In **Render Dashboard** → **New +** → **Blueprint** (uses `codearena/render.yaml`) **or** **New Web Service**:
   - **Runtime**: `Docker`
   - **Root Directory**: `codearena/backend` (or `backend` if `codearena/` is repo root)
   - **Dockerfile Path**: `./Dockerfile` (includes Java 21, Python 3, Node.js, g++, .NET 8, and PHP 8)
   - **Health Check Path**: `/actuator/health`
3. Set the Environment Variables:
   - `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DB`, `MYSQL_USER`, `MYSQL_PASSWORD`
   - `JWT_SECRET` (random 32+ character string)
   - `CORS_ALLOWED_ORIGINS`: `https://<your-site>.netlify.app,http://localhost:5174`
4. Copy your Render backend URL (e.g., `https://codearena-backend.onrender.com`).

---

## 3. Deploy Frontend on Netlify
1. In **Netlify** → **Add new site** → **Import an existing project** (or drag-and-drop `dist/` after building).
2. Configure build settings (pre-configured in `frontend/netlify.toml`):
   - **Base directory**: `codearena/frontend` (or `frontend` if `codearena/` is repo root)
   - **Build command**: `npm run build`
   - **Publish directory**: `dist`
3. Add Environment Variable in Netlify:
   - `VITE_API_BASE` = `https://codearena-backend.onrender.com/api`
4. Trigger **Deploy site**.
