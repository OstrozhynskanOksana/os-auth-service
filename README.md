# auth-service

Registers users, logs them in with email/password or Google, and returns a JWT. Port `8081`.

## API

| Method | Path | Description | Success |
|---|---|---|---|
| POST | `/auth/register` | Register with email and password | 201 |
| POST | `/auth/login` | Log in with email and password | 200 |
| GET | `/oauth2/authorization/google` | Log in with Google (open in a browser) | 302 |
| GET | `/v3/api-docs` | OpenAPI spec (YAML: `/v3/api-docs.yaml`) | 200 |

Request:

```json
{ "email": "user@example.com", "password": "password123" }
```

Response (the same for Google login):

```json
{ "email": "user@example.com", "jwt": "<token>" }
```

Password: at least 8 characters, at most 72 bytes. Email is not case-sensitive.

## Errors

`400` invalid request, `401` wrong email or password or failed Google login,
`403` Google email not verified, `409` email already registered.

Error body:

```json
{ "status": 401, "message": "Invalid email or password", "timestamp": "2026-01-01T12:00:00Z" }
```

## JWT

Valid for 1 hour. Contains the user id (`sub`), email (`user`), `role` (`USER` or `ADMIN`)
and `tier` (`REGULAR`, `PREMIUM` or `VIP`).

## Configuration

Copy `.env.example` to `.env` in the project root and fill in all values:

| Variable | Description |
|---|---|
| `GOOGLE_CLIENT_ID` | Google OAuth2 client id |
| `GOOGLE_CLIENT_SECRET` | Google OAuth2 client secret |
| `JWT_SECRET` | Base64 key, at least 32 bytes |
| `AUTH_DB_URL` | Locally `jdbc:postgresql://localhost:5432/auth_db` |
| `AUTH_DB_USERNAME` | Locally `onlinestore` |
| `AUTH_DB_PASSWORD` | Locally `onlinestore` |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker address `localhost:9092` |

In Google Cloud Console, add the redirect URI `http://localhost:8081/login/oauth2/code/google`.

## Database and events

PostgreSQL database `auth_db`, table `users`. Migrations are in `src/main/resources/db/migration`.

After a new user is saved, the service sends a message to the Kafka topic `user-registered`
with `userId`, `email`, `provider` and `createdAt`.

## Run locally

From the project root:

```
docker compose up -d postgres kafka
./gradlew bootRun
```
