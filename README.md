# VentureSeed Microservices

VentureSeed is a Spring-based crowdfunding back end. It consists of independent Auth, Campaign, and Contribution services, discovered through Eureka and accessed through one API gateway.

## Architecture

```text
Browser / client
       |
API Gateway :8080  -- JWT validation and CORS
       |--- Auth service :8084 -------- PostgreSQL: ventureseed_auth
       |--- Campaign service :8083 ---- PostgreSQL: ventureseed_campaign
       |--- Contribution service :8082 - PostgreSQL: ventureseed_contribution
                                           |
                                OpenFeign internal update
                                           v
                                     Campaign service

Eureka discovery server :8761
```

All services register with `eureka-server`; gateway routes use the service names rather than fixed host/port targets. The contribution-to-campaign call also uses service discovery.

### Load-balancing demonstration

The Gateway uses Spring Cloud LoadBalancer for every service route. Start a second Campaign Service instance with a different port and instance ID, then call the diagnostic endpoint repeatedly through the Gateway:

```powershell
cd campaign-service
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8085 --eureka.instance.instance-id=campaign-service:8085"
```

```text
GET /api/campaigns/instance
```

The response returns the instance ID that handled the request. With instances on ports `8083` and `8085`, repeated calls through `http://localhost:8080` demonstrate discovery-backed load balancing.

## Prerequisites and configuration

- JDK 17 and Maven Wrapper support
- PostgreSQL listening on port `5433`, with databases `ventureseed_auth`, `ventureseed_campaign`, and `ventureseed_contribution`
- A shared `JWT_SECRET` and `INTERNAL_SERVICE_KEY` for real deployments

Sensitive values are not stored in the property files. Set these environment variables before starting services:

```powershell
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "<database-password>"
$env:JWT_SECRET = "<a-long-random-HS256-secret>"
$env:INTERNAL_SERVICE_KEY = "<a-separate-long-random-service-key>"
```

Start services in this order, each in a separate terminal:

```powershell
cd eureka-server; .\mvnw.cmd spring-boot:run
cd auth-service; .\mvnw.cmd spring-boot:run
cd campaign-service; .\mvnw.cmd spring-boot:run
cd contribution-service; .\mvnw.cmd spring-boot:run
cd api-gateway; .\mvnw.cmd spring-boot:run
```

Visit `http://localhost:8761` to confirm all four clients are registered. Use the gateway at `http://localhost:8080` for client API calls.

## Frontend

The responsive VentureSeed frontend is bundled directly into `api-gateway`. Once the gateway has started, open `http://localhost:8080` in a browser. It uses the gateway's same-origin API routes for registration, login, live campaign discovery, campaign creation, and contributions—there is no separate frontend server or CORS configuration to run.

## API reference

Unless stated otherwise, send `Authorization: Bearer <token>` through the gateway. Responses from validation errors use a consistent JSON error body. IDs used to identify a campaign creator or contribution backer come from the authenticated JWT and are never accepted from the request body.

| Method | Gateway path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Public | Register a `BACKER` (default) or `CREATOR`; an `ADMIN` role cannot be self-assigned. |
| POST | `/api/auth/login` | Public | Authenticate and receive a signed JWT. |
| GET | `/api/auth/profile` | Signed-in user | Confirm the current authenticated user. |
| POST | `/api/campaigns` | `CREATOR`, `ADMIN` | Create a campaign. The creator is taken from the token. |
| GET | `/api/campaigns` | Signed-in user | List campaigns. |
| GET | `/api/campaigns?status=ACTIVE` | Signed-in user | List only `ACTIVE` or `FUNDED` campaigns. |
| GET | `/api/campaigns/{id}` | Signed-in user | Get one campaign. |
| PUT | `/api/campaigns/{id}` | Owner, `ADMIN` | Update a campaign's editable fields. |
| DELETE | `/api/campaigns/{id}` | Owner, `ADMIN` | Delete a campaign. |
| GET | `/api/campaigns/creator/{creatorId}` | Signed-in user | List campaigns for a creator. |
| POST | `/api/contributions` | `BACKER`, `CREATOR`, `ADMIN` | Record a contribution and increase the target campaign total. Backer ID is taken from the token. Returns `409 Conflict` if the campaign is already funded. |
| GET | `/api/contributions` | `ADMIN` | List all contributions. |
| GET | `/api/contributions/{id}` | Owner, `ADMIN` | Get one contribution. |
| GET | `/api/contributions/backer/{backerId}` | Same backer, `ADMIN` | List a backer's contributions. |
| GET | `/api/contributions/campaign/{campaignId}` | Signed-in user | List campaign contributions. |

`PUT /api/campaigns/{id}/contribution` is deliberately not a public client API. It is used only by contribution-service with `X-Internal-Service-Key`; it increments the campaign total and changes the campaign status to `FUNDED` once the target is reached. Any later contribution is rejected with a `409 Conflict`, keeping the campaign amount from exceeding its target.

### Request examples

```json
POST /api/auth/register
{
  "name": "Asha Rao",
  "email": "asha@example.com",
  "password": "strong-password",
  "role": "CREATOR"
}
```

```json
POST /api/campaigns
{
  "title": "Community solar",
  "description": "A solar installation for the community.",
  "targetAmount": 50000.00,
  "deadline": "2026-12-31"
}
```

```json
POST /api/contributions
{
  "campaignId": 1,
  "amount": 250.00
}
```

## Test coverage

Each data service has an H2-backed `test` profile, so context tests do not require PostgreSQL or Eureka. Unit tests cover JWT generation/parsing, campaign ownership/defaults, and authenticated contribution processing and its downstream campaign call.

The test suite also includes an HTTP integration test for protected campaign routes, a Gateway authentication-filter test, and a consumer contract test that locks the Feign route, service name, and required parameters between Contribution Service and Campaign Service.

Run each service test suite with:

```powershell
cd <service-directory>
.\mvnw.cmd test
```
