# AfriBank Backend — Setup Guide

## Prerequisites
- Java 21 (download from https://adoptium.net — get Eclipse Temurin 21)
- PostgreSQL 18 installed with database `afribank` created
- pgAdmin 4 (to verify tables)

## Step 1 — Check Java is installed
Open Command Prompt and run:
```
java -version
```
You should see: `openjdk version "21.x.x"`

If not installed, download from: https://adoptium.net/temurin/releases/?version=21

## Step 2 — Database is already configured
The password in `src/main/resources/application.yml` is already set to `atlanta2025`.
If you used a different password, open that file and update the `password:` line.

## Step 3 — Run the backend
Open Command Prompt in this folder (afribank-backend) and run:
```
gradlew.bat bootRun
```

First run will download Gradle and all dependencies — takes 2-3 minutes.
Subsequent runs start in about 10 seconds.

## Step 4 — Verify it's working
Open your browser and go to:
```
http://localhost:8080/actuator/health
```
You should see: `{"status":"UP"}`

## Step 5 — Verify tables in pgAdmin
Open pgAdmin, expand: Servers > PostgreSQL 18 > Databases > afribank > Schemas > public > Tables

You should see all 8 tables:
- accounts
- auth_challenges
- device_keys
- fx_rates
- handles
- identities
- offline_queue
- transactions

## API Endpoints
| Method | URL | Description |
|--------|-----|-------------|
| POST | /api/auth/register | Register new user |
| POST | /api/auth/challenge | Get login nonce |
| POST | /api/auth/verify | Verify ECDSA signature, get JWT |
| GET  | /api/auth/me | Get current user |
| POST | /api/transfer | Send money |
| GET  | /api/transactions | Transaction history |
| GET  | /api/balance | Wallet balances |
| GET  | /api/fx/quote | FX rate quote |
| POST | /api/sync | Sync offline queue |

## Test with curl
```
curl http://localhost:8080/actuator/health
```
