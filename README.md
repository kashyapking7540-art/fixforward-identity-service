# FixForward Identity Service

Identity and authentication microservice for FixForward, responsible for user registration, login, JWT authentication and role-based access control.

## 1. Overview

The Identity Service provides authentication and identity management capabilities for the FixForward platform.

### Responsibilities

- User registration
- User login and credential verification
- Secure password hashing using BCrypt
- JWT access-token generation and validation
- Role-based access control
- Authenticated customer endpoint

### Supported Roles

| Role | Description |
|---|---|
| CUSTOMER | Customer users |
| PROVIDER | Service providers |
| ADMIN | Platform administrators |

## 2. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend development |
| Spring Boot 4.2.0 | Application framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database persistence |
| PostgreSQL | Relational database |
| Flyway | Database migrations |
| Maven | Build management |
| JWT | Token-based authentication |
| BCrypt | Password hashing |
| Springdoc OpenAPI | API documentation |
| Docker | Containerization |

## 3. Project Structure

```text
fixforward-identity-service/
│
├── .github/
│   └── workflows/
│       └── identity-service-ci.yml
│
├── .mvn/
│
├── src/
│   ├── main/
│   │   ├── java/com/fixforward/identity/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   └── service/
│   │   │
│   │   └── resources/
│   │       ├── db/migration/
│   │       └── application.properties
│   │
│   └── test/
│
├── Dockerfile
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## 4. Prerequisites

Install the following software:

- Java Development Kit 21
- Docker Desktop
- PostgreSQL 17 or compatible version
- Git
- Visual Studio Code or another Java IDE

## 5. Environment Configuration

The application uses environment variables for database credentials and JWT configuration.

Create a local `.env` file in the project root.

Example:

```dotenv
DB_USERNAME=your_database_username
DB_PASSWORD=your_database_password
JWT_SECRET=your_base64_encoded_jwt_secret
```

Never commit `.env` or actual credentials to GitHub.

The JWT secret must be Base64-encoded and decode to at least 32 bytes.

The application uses the following database configuration:

| Property | Default |
|---|---|
| Database | fixforward_identity_db |
| Host | localhost |
| Port | 5432 |
| Driver | PostgreSQL |

## 6. Database Setup

Create a PostgreSQL database named:

```text
fixforward_identity_db
```

Configure the database username and password through environment variables.

Flyway automatically executes database migrations during application startup.

Hibernate validates the database schema against the JPA entities.

## 7. Running Locally

Open the project directory in a terminal.

Build and verify:

```powershell
.\mvnw.cmd clean verify
```

Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

The service starts at `http://localhost:8080` by default (override with `SERVER_PORT`).

## 8. Docker Deployment

The project includes a multi-stage Dockerfile using Java 21.

The Docker image can be built with:

```powershell
docker build -t fixforward-identity-service:local .
```

The container listens on port 8080.

When running the container, configure:

| Environment Variable | Description |
|---|---|
| DB_HOST | PostgreSQL hostname |
| DB_PORT | PostgreSQL port |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| JWT_SECRET | Base64-encoded JWT secret |

For PostgreSQL running on the Windows host, Docker Desktop can use `host.docker.internal` as the database hostname.

## 9. API Endpoints

Base URL:

```text
http://localhost:8080/api/v1/identity
```

| Method | Endpoint | Description |
|---|---|---|
| POST | /register | Register a new customer |
| POST | /register/provider | Register a provider login account |
| POST | /login | Authenticate a user |
| GET | /customer/me | Retrieve authenticated customer identity |

### Customer registration

```http
POST /api/v1/identity/register
Content-Type: application/json
```

Example request:

```json
{
  "fullName": "Rahul Sharma",
  "email": "rahul@example.com",
  "password": "ExamplePassword123",
  "phoneNumber": "9876543210"
}
```

Successful registration returns HTTP 201 Created.

### Provider registration

```http
POST /api/v1/identity/register/provider
Content-Type: application/json
```

Provider sign-up creates a `PROVIDER` login account. The provider signs in and
submits a business profile through the Provider portal; that profile starts
pending administrator verification. There is no public administrator
registration endpoint.

### Single administrator provisioning

Set `FIXFORWARD_ADMIN_EMAIL`, `FIXFORWARD_ADMIN_FULL_NAME`, and
`FIXFORWARD_ADMIN_PASSWORD` before starting Identity Service. Startup reconciles
the configured account as the only enabled administrator:

- The configured email becomes an enabled `ADMIN` account.
- Existing accounts with the `ADMIN` role are demoted to `CUSTOMER` and disabled.
- Public customer and provider registration cannot create an administrator.

Use the email and password configured in the environment. Keep the password in
an ignored local `.env` file or secret manager; do not put credentials in source
control.

### Login

```http
POST /api/v1/identity/login
Content-Type: application/json
```

Example request:

```json
{
  "email": "rahul@example.com",
  "password": "ExamplePassword123"
}
```

Successful login returns an access token and token expiration information.

### Customer Identity

```http
GET /api/v1/identity/customer/me
Authorization: Bearer <access_token>
```

Returns the authenticated user's email and role.

## 10. Authentication and Authorization

The service uses stateless JWT-based authentication.

Authentication flow:

1. A user registers with their details.
2. The password is hashed using BCrypt.
3. The user logs in with their credentials.
4. The service validates the credentials.
5. A JWT access token is generated.
6. The client sends the token in subsequent authenticated requests.
7. Spring Security validates the token and checks the user's role.

JWT expiration is configured for 3600 seconds (one hour).

## 11. API Documentation

Swagger UI is available at:

http://localhost:8080/swagger-ui/index.html

OpenAPI documentation is available at:

http://localhost:8080/v3/api-docs

## 12. Testing

Run the complete test suite:

```powershell
.\mvnw.cmd clean verify
```

Authentication API scenarios have been manually tested using Postman, including:

- Successful registration
- Duplicate email registration
- Successful login
- Incorrect password
- Unknown email
- Access without a JWT
- Access with a valid JWT
- Access with an invalid JWT
- Invalid registration input

## 13. Continuous Integration

GitHub Actions is configured to:

- Build the application using Java 21.
- Start a PostgreSQL service for CI testing.
- Execute Maven verification.
- Run on pull requests targeting `main` and pushes to configured branches.

## 14. Security Considerations

- Passwords are stored using BCrypt hashing.
- JWT secrets are supplied through environment variables.
- Database credentials are not committed to source control.
- Protected endpoints require valid JWT authentication.
- Role-based authorization is enforced through Spring Security.
- The application uses stateless session management.

## 15. Repository

GitHub repository:

https://github.com/FixForward/fixforward-identity-service

---

**FixForward — Identity Service**

Part of the FixForward microservices platform.


## 16. OAuth2 service-to-service authentication

Identity Service also acts as the OAuth2 Authorization Server for internal machine clients. The Matching Service client uses the standard client-credentials grant and is restricted to the `matching.read` scope.

Token endpoint:
```http
POST /oauth2/token
Authorization: Basic base64(MATCHING_OAUTH2_CLIENT_ID:MATCHING_OAUTH2_CLIENT_SECRET)
Content-Type: application/x-www-form-urlencoded

grant_type=client_credentials&scope=matching.read
```

The authorization server issues short-lived RS256 JWT access tokens (five minutes) with the configured issuer, audience, client identity and scope. The public signing key is published at `/oauth2/jwks`. Customer login tokens remain on the existing HS256 flow and are not service credentials.

Configure these environment variables from a secure secret store:
- `OAUTH2_ISSUER`
- `OAUTH2_AUDIENCE`
- `MATCHING_OAUTH2_CLIENT_ID`
- `MATCHING_OAUTH2_CLIENT_SECRET`
- `OAUTH2_RSA_PUBLIC_KEY_BASE64` (X.509 SubjectPublicKeyInfo DER)
- `OAUTH2_RSA_PRIVATE_KEY_BASE64` (PKCS#8 DER)
- `OAUTH2_SIGNING_KEY_ID`

Generate an RSA key pair locally (do not commit either file):

```powershell
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out oauth2-private.pem
openssl pkey -in oauth2-private.pem -pubout -out oauth2-public.pem
```

The service expects Base64-encoded DER. Convert PEM to DER:

```powershell
openssl pkcs8 -topk8 -nocrypt -in oauth2-private.pem -outform DER -out oauth2-private.der
openssl pkey -pubin -in oauth2-public.pem -pubout -outform DER -out oauth2-public.der
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\oauth2-private.der)))
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\oauth2-public.der)))
```

Never commit generated private keys or client secrets. Rotate the RSA key by publishing the replacement public key and coordinating resource-server trust before switching the signing key.


## K1 API regression collection

Import these files into Postman:
- `postman/Identity-Service-K1.postman_collection.json`
- `postman/Identity-Service-K1.postman_environment.json`

Select the local environment and provide a disposable test password in the `testPassword` secret variable. The collection creates a unique synthetic email address, registers the customer, tests duplicate registration, logs in, saves the access token, checks the customer profile, verifies provider-role denial, and checks missing/invalid token handling.

Run with Newman after starting the local Identity Service:

```bash
newman run postman/Identity-Service-K1.postman_collection.json \
  -e postman/Identity-Service-K1.postman_environment.json
```

## Local container build (not production deployment)

Build the image:

```bash
docker build -t fixforward-identity-service:local .
```

Run it with the same required database, RSA JWT and OAuth2 client environment variables documented below. The application listens on port 8080 by default; override it with `SERVER_PORT` if needed. The Dockerfile uses a non-root runtime user.

Production deployment, image publishing and rollout are intentionally outside this repository task.


## Dedicated Quotation Service OAuth2 client

The Quotation Service machine client is registered separately from the Matching Service client and is restricted to the `matching.read` scope. Configure `QUOTATION_OAUTH2_CLIENT_ID` and `QUOTATION_OAUTH2_CLIENT_SECRET` independently using a secure secret store; do not reuse Matching credentials or commit either value. For Repair Request and Matching internal APIs, configure `OAUTH2_AUDIENCE=fixforward-internal-services` consistently across Identity Service token issuance and the consuming resource servers.
