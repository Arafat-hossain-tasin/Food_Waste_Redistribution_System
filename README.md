# খাও দাও · Food Waste Redistribution System

A team software engineering project connecting surplus-food donors with NGOs and individuals through inventory-aware matching, verification, pickup and rider delivery.

**Hosted demo:** [Visit Khao Dao](https://food-rescue-ozny.onrender.com/). This is the existing Food Rescue demo URL; its availability and deployment revision have not been independently verified.

## Features

- Donor registration and food donation management, quantity and expiry tracking.
- NGO and individual food requests, stock reservation and cancellation.
- Automatic matching that prioritizes compatible, earliest-expiring food.
- Rider assignment, pickup, delivery completion and location tracking.
- Admin account verification, reporting and statistics.
- Role-based authorization, BCrypt password hashing, expiring sessions and transactional inventory control.

## UML class diagram

![Food Rescue UML class diagram](project/docs/Food_Rescue_UML.png)

The diagram shows selected classes and operations in the merged backend; method parameters and some supporting classes are omitted for readability.

## Team responsibilities

| Member | Module |
|---|---|
| Arafat Hossain | Core API controllers, shared utilities, integration, frontend, database and deployment |
| Mahi | Authentication, account approval and session management |
| Sibat | Food donation and inventory |
| Rupom | Food requests, delivery workflow and tracking |
| Jinat | Smart matching, scheduling and reporting |

## Technology stack

Java 21, Spring Boot, Spring Security, JDBC, Maven, Flyway, PostgreSQL (production configuration), H2 (local database), HTML, CSS, JavaScript, Docker and Render configuration.

## Run locally (Windows PowerShell)

Install Java 21 and Maven. From the repository root:

```powershell
cd project
powershell -ExecutionPolicy Bypass -File .\start.ps1
```

Choose a private admin password of at least 12 characters when prompted. Open http://localhost:8080.

## Build and test

From the repository root:

```powershell
mvn -f project/backend/pom.xml clean test
```

## Architecture and deployment

The application separates REST controllers, business services and JDBC repositories. The frontend consumes the REST API. Scheduled matching and session cleanup run every 30 seconds while the application is active. Flyway creates the database schema. Docker and Render configuration are in `project/`; use the correct service root and set credentials via private environment variables.

- [Backend source](project/backend/src/main/java/bd/khaodao)
- [Database schema](project/backend/src/main/resources/db/migration/V1__initial.sql)
- [Tests](project/backend/src/test/java/bd/khaodao)
- [Project documentation](project/README.md)
- [Deployment guide](project/docs/DEPLOY-BN.md)

Payment collection, password recovery and background mobile GPS are not implemented. Delivery fees and ETA are estimates.

## Collaboration

[Commit history](https://github.com/Arafat-hossain-tasin/Food_Waste_Redistribution_System/commits/main/) · [Pull requests](https://github.com/Arafat-hossain-tasin/Food_Waste_Redistribution_System/pulls?q=is%3Apr+is%3Aclosed) · [Contributors](https://github.com/Arafat-hossain-tasin/Food_Waste_Redistribution_System/graphs/contributors)







Login: https://khaodao-food-rescue-dhaka.vercel.app

Email: arafat07190@gmail.com
Password: WZcW_gAAJ-xGxIPShcdOx8eZ2ZX7Wu4K!a7
