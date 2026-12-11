# খাও দাও: চালানো ও free hosting

এই project-এ Java Spring Boot backend ও frontend একই server থেকে চলে। Local development-এ H2 file database নিজে তৈরি হয়; hosting-এ Neon PostgreSQL ব্যবহার করবে। Database table Flyway নিজে তৈরি করে। Cloud account এখনো তৈরি হয়নি, তাই live deployment এবং cloud database connection এখনো হয়নি।

## ১. নিজের কম্পিউটারে চালাও

Java 21 LTS ও Maven 3.6.3+ recommended। এই workspace-এর `tools/`-এ Maven রাখা আছে। বর্তমানে কম্পিউটারে Java 26 আছে; build/test করা হলেও Spring Boot 3.5-এর documented compatibility Java 25 পর্যন্ত। Hosting Docker Java 21 ব্যবহার করে।

Project terminal-এ:

```powershell
.\start.ps1
```

প্রথমে অন্তত ১২ অক্ষরের নতুন admin password চাইবে। লিখলে screen-এ দেখা যাবে না। তারপর `http://localhost:8080` খোলো। Admin username `admin`; password তুমি যেটি দিয়েছ। সাধারণ user registration দিয়ে ADMIN হওয়া যায় না।

Default database `data/foodrescue.mv.db` (working directory অনুযায়ী)। Restart করলেও data থাকবে। প্রথম admin তৈরি হওয়ার পর `ADMIN_PASSWORD` বদলালে আগের password নিজে থেকে বদলায় না। Local database file মুছলে সব local data হারাবে।

## ২. GitHub account ও repository

1. https://github.com/signup থেকে account তৈরি করো।
2. New repository → `food-rescue` → **Private** বেছে নাও।
3. এই project folder-এর contents upload করো। `backend`, `assets`, `Dockerfile`, `api.js`, `index.html`, `render.yaml` অবশ্যই থাকবে। `tools/`, `backend/target/`, `data/`, `.env` upload করবে না। অনেক file হলে GitHub Desktop দিয়ে “Add existing repository” / “Create repository” করে publish করো।
4. Dockerfile project root-এ থাকবে; repository-এর ভিতরে অতিরিক্ত enclosing folder রেখো না।

## ৩. Neon-এ PostgreSQL database

1. https://console.neon.tech থেকে GitHub দিয়ে signup করো।
2. **Free** plan-এ project `khao-dao` তৈরি করো। Region হিসেবে Render server-এর কাছে যে region available তা বেছে নাও।
3. Dashboard-এর **Connect** থেকে database name, host, role/user ও password নাও। Pooled host থাকলে সেটি ব্যবহার করো। JDBC connection string option থাকলে সেটি বেছে নাও।
4. Spring-এর `DATABASE_URL` হবে এই format-এ:

```textj
jdbc:postgresql://YOUR-HOST/neondb?sslmode=require
```

`YOUR-HOST` Neon-এর আসল host দিয়ে বদলাও; database name অন্য হলে `neondb`-ও বদলাও। `postgresql://user:password@host/db` সরাসরি এখানে বসাবে না। Username/password আলাদা environment variable হবে। `channel_binding=require` PostgreSQL JDBC-র জন্য copy করার দরকার নেই।

## ৪. Render-এ frontend + backend deploy

1. https://dashboard.render.com থেকে GitHub দিয়ে account তৈরি করো।
2. **New → Web Service → Git Provider** থেকে `food-rescue` repository connect করো।
3. Runtime: **Docker**। Root Directory: খালি। Dockerfile Path: `./Dockerfile`। Instance Type: **Free**।
4. Environment-এ নিচের values বসাও:

| Key | Value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DATABASE_URL` | `jdbc:postgresql://YOUR-HOST/neondb?sslmode=require` |
| `DATABASE_USERNAME` | Neon-এর database role |
| `DATABASE_PASSWORD` | Neon-এর database password |
| `ADMIN_USERNAME` | `admin` অথবা তোমার পছন্দের username |
| `ADMIN_PASSWORD` | নতুন unique ১২+ অক্ষরের password, সর্বোচ্চ ৭২ bytes |

5. Health Check Path: `/api/health`। **Create Web Service** চাপো। প্রথম build-এ dependencies নামাতে সময় লাগবে।
6. Deploy সফল হলে Render-এর `https://...onrender.com` address-এ পুরো website খোলো। Frontend ও API একই address-এ, তাই আলাদা CORS/API URL configuration লাগবে না।
7. বিকল্প: **New → Blueprint** দিয়ে repository বেছে নিলে `render.yaml` configuration পড়বে; একই environment values দেবে।

## ৫. ব্যবহার করে যাচাই

1. `/api/health` খুলে `{"status":"ok"}` দেখো।
2. Admin হিসেবে login করে dashboard দেখো।
3. আলাদা browser/incognito-তে DONOR account খোলো, food donation দাও।
4. NGO/Individual/Rider registration-এর পর admin-এর “Users & NGOs” থেকে approve করো।
5. Approved receiver খাবার order করতে পারবে। Pickup হলে donor “Handed over” দেবে। Delivery হলে approved rider Accept → Picked up → Delivered করবে।
6. Receiver-এর smart request একই category-র পর্যাপ্ত quantity থাকলে শিগগির expire হওয়া donation-এ বরাদ্দ হবে। Matching প্রতি ৩০ সেকেন্ডে এবং admin button থেকে চলে; server sleep করলে job চলবে না।
7. Restart/redeploy-এর পর একই Neon database থাকলে user ও donation থাকবে।

## Free plan-এর সীমা (১৬ নভেম্বর ২০২৬-এ যাচাই)

- Render Free web service ১৫ মিনিট inactive থাকলে sleep করে; পরের visitor-এর প্রথম load ধীর হতে পারে। Free instance hours/bandwidth limits আছে। [Render free documentation](https://render.com/docs/free)।
- Render-এর Free PostgreSQL ৩০ দিন পর expire করে, তাই এই setup Neon ব্যবহার করে।
- Neon Free plan-এ বর্তমানে project প্রতি ১ GB storage ও মাসে ১০০ CU-hours আছে। Quota ও pricing বদলাতে পারে; signup-এর সময় [Neon pricing](https://neon.com/pricing) দেখো। Free plan-এ থাকো; paid upgrade-এর প্রয়োজন নেই এই ছোট setup-এর জন্য।
- Proof database-এ রাখায় storage দ্রুত ভরতে পারে; video MP4/WebM সর্বোচ্চ ২ MB। বড় app-এর জন্য private object storage যোগ করা দরকার।
- Delivery fee শুধু estimate ও display; কোনো payment gateway দিয়ে টাকা সংগ্রহ হয় না। ETA সরল distance estimate, road routing নয়। Rider-এর GPS browser খোলা থাকা ও location permission-এর ওপর নির্ভর করে।
- Password reset/email verification/OAuth এখনো নেই; login screen-এ recovery unavailable দেখায়। Public use-এর আগে backups, monitoring, signup abuse protection এবং recovery ব্যবস্থা যোগ করো। Login-এ account প্রতি মিনিটে ১০টি attempt limit আছে (এক server instance-এর জন্য)।

## সমস্যা হলে

- “Set ADMIN_PASSWORD…” → Render environment-এ password ঠিক করো, redeploy করো।
- Database connection failed → JDBC prefix, host, database name, username, password এবং `sslmode=require` যাচাই করো। Production profile-এ H2 fallback নেই।
- Registration-এর পর order হয় না → admin approval লাগবে।
- Live Server ব্যবহার করলে port 5500/5501 থেকে frontend নিজে localhost:8080 API ব্যবহার করবে; port 5501 হলে CORS_ORIGINS-এ origin যোগ করো। সরাসরি 8080 ব্যবহার করাই সহজ।
- Server logs-এ secret paste করো না। Chat-এ password/connection secret পাঠানোর দরকার নেই।

## Build ও test

```powershell
.\tools\apache-maven-3.9.11\bin\mvn.cmd -f backend/pom.xml "-Dmaven.repo.local=$PWD/tools/m2" test
.\tools\apache-maven-3.9.11\bin\mvn.cmd -f backend/pom.xml "-Dmaven.repo.local=$PWD/tools/m2" package
```

JAR: `backend/target/food-rescue-1.0.0.jar`। GitHub-এ code update করলে Render auto-deploy করবে (যদি auto-deploy enabled থাকে)।
