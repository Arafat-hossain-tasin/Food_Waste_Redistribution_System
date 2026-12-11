# খাও দাও — Food Rescue

Java Spring Boot backend, connected frontend, PostgreSQL hosting configuration, and local persistent H2 database.

## চালাও

```powershell
.\start.ps1
```

Admin password প্রথমবার terminal-এ দেবে (কমপক্ষে ১২ অক্ষর)। Website: http://localhost:8080 । Admin username: `admin`। Java 21 LTS recommended; Maven এই workspace-এর tools folder-এ আছে।

## যা তৈরি হয়েছে

- Registration/login/logout, BCrypt password hashes, expiring database sessions
- Donor, NGO, Individual, Rider এবং Admin-এর role-based authorization
- Admin registration review ও private supporting proof
- Donation create/edit/delete, stock reservation, cancellation-এ stock ফেরত
- Food request, earliest-expiry matching, ৩০ সেকেন্ডের scheduler
- Rider assignment, pickup/delivery states, GPS tracking এবং reports
- Flyway database migrations, Dockerfile এবং Render Free deployment configuration
- Integration tests: authentication, approval, privacy, state transitions, expiry matching এবং concurrent stock reservation

## Free hosting

**[সম্পূর্ণ বাংলায় account খোলা, database connection ও hosting নির্দেশনা](docs/DEPLOY-BN.md)**

GitHub → Neon Free PostgreSQL → Render Free Docker web service। Frontend/backend একই URL-এ চলে। Cloud account না থাকায় live deployment এখনো করা হয়নি। PostgreSQL connection Render-এর environment variables দিয়ে দিতে হবে; local H2 database স্বয়ংক্রিয়ভাবে যুক্ত হয়।

## Files

- `backend/` — Java API, security, migrations ও tests
- `assets/`, `index.html`, `api.js` — frontend ও API adapter
- `start.ps1` — local startup
- `Dockerfile`, `render.yaml` — hosting setup
- `docs/DEPLOY-BN.md` — setup, environment variables, testing, free-tier limits

Payment collection, password recovery এবং background mobile GPS এখনো implement করা হয়নি। Delivery fee/ETA estimate। Image/video proof database-এ থাকে, সর্বোচ্চ প্রায় ২ MB; scale বাড়লে private object storage লাগবে।
