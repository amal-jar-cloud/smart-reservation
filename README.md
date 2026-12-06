# Smart Reservation

A distributed reservation system for shared workspaces: hot desks, private offices, meeting rooms, phone booths and event spaces. Members book a place for a time slot, see who else is using a resource, and get live notifications. Administrators manage the catalogue and see every booking.

Built as a university Distributed Systems project, with a focus on real distributed communication rather than libraries that are only listed.

## Technologies and where they are used

| Technology | Role in the system | Where to look |
|---|---|---|
| **Java RMI** | Synchronous calls from the gateway to the core service (bookings, resources, users) | `common/.../rmi`, `rmi-server/.../server/rmi`, `rmi-client` |
| **JNDI** | Looks up RMI services in the registry, and JMS connection factory and topic | `rmi-client/RmiServiceLocator`, `messaging/JmsResources` |
| **JMS (Apache ActiveMQ Artemis)** | Asynchronous events on the topic `ReservationEvents`, with a durable subscriber | `messaging`, `notification-service` |
| **PostgreSQL + JDBC** | Storage, with row locks for concurrency | `rmi-server/.../server/service`, `schema.sql` |
| **Spring Boot 4** | REST gateway, validation, error mapping | `backend-api` |
| **JWT + BCrypt** | Authentication and password hashing | `backend-api/.../security` |
| **Angular 21** | Web interface: catalogue, dashboard, bookings, admin | `frontend` |
| **Docker Compose** | PostgreSQL and Artemis, started with one command | `infra/docker-compose.yml` |
| **GitHub Actions** | Build and unit tests on every push | `.github/workflows/ci.yml` |

## Architecture

```mermaid
flowchart LR
    subgraph Browser
        UI[Angular app :4200]
    end

    subgraph Gateway
        API[backend-api<br/>Spring Boot :8080<br/>REST, JWT, BCrypt]
    end

    subgraph Core
        RMI[rmi-server<br/>RMI registry :1099<br/>services :1100]
        DB[(PostgreSQL :5432)]
    end

    subgraph Messaging
        BROKER[[Artemis broker :61616<br/>topic ReservationEvents]]
        NOTIF[notification-service<br/>durable subscriber]
    end

    UI -- "REST / JSON + Bearer token" --> API
    API -- "RMI, located by JNDI" --> RMI
    RMI -- "JDBC, row locks" --> DB
    RMI -- "JMS publish after commit<br/>(JNDI: ConnectionFactory, Topic)" --> BROKER
    BROKER -- "durable subscription" --> NOTIF
    BROKER -- "durable subscription" --> API
```

**Synchronous (RMI and REST):** every request that needs an answer now, such as booking, cancelling or listing.
**Asynchronous (JMS):** facts that happened, such as "reservation created" or "cancelled". The core does not wait for subscribers, and a subscriber that is offline gets its events when it returns.

## Key design decisions

- **Capacity is enforced in the core, under a row lock.** A booking locks its resource row, sums the seats already booked for the period, and is refused if the request does not fit. Twenty concurrent requests for a one-seat room produce exactly one booking. The test `ReservationConcurrencyTest` proves this.
- **Clients never send their identity.** The user comes from the signed JWT. A booking request cannot name another user.
- **Sign-up always creates a `USER`.** Administrators are promoted by the system operator, because a role that anyone can choose is not a role.
- **Privacy in bookings.** Every member sees when a resource is taken. The booker's name and purpose are shown only to the owner and to administrators.
- **Events are published after the database commit**, so no subscriber ever sees a booking that was rolled back.
- **Concurrency-safe services.** RMI calls run on a thread pool. Services hold no mutable state, and each call uses its own connection and transaction.
- **Failures are explicit.** Business errors cross RMI as checked exceptions and become HTTP 409, 404 or 400. An unreachable core becomes HTTP 503, and the gateway drops its cached stub so it finds the service again after a restart.

## Repository layout

| Module | Purpose |
|---|---|
| `common` | Shared contract: DTOs, enums, exceptions, RMI interfaces, JMS event. No Spring. |
| `messaging` | JNDI lookup of JMS resources, publisher, durable subscriber |
| `rmi-server` | Core service: RMI objects, JDBC services, schema, concurrency test |
| `rmi-client` | JNDI locator, stub cache, facades used by the gateway |
| `backend-api` | Spring Boot REST gateway with JWT security |
| `notification-service` | Durable JMS subscriber that prints notifications |
| `frontend` | Angular application |
| `infra` | Docker Compose for PostgreSQL and Artemis |
| `docs` | Demo script and extra notes |

## Running the project

### Prerequisites

- JDK 17, Maven (IntelliJ bundles it), Docker (in a Linux VM or on the host), Node.js 22 or newer

### 1. Start the infrastructure

```bash
cd infra
cp .env.example .env        # edit the passwords if you like
docker compose up -d
docker compose ps           # postgres must be healthy
```

PostgreSQL listens on `5432`, and the Artemis broker on `61616`, with its console on `8161`. If the database runs in a VM, forward those ports to the host, or set `SRMS_DB_URL` to the VM address.

### 2. Start the Java services, in this order

1. `com.smartreservation.server.RmiServerMain`: creates the schema and binds the RMI services. Expected output: `Bound reservation, resource, user and health services. JMS publisher ready.`
2. `com.smartreservation.notification.NotificationServiceMain`: listens on the durable subscription `notification-service-sub`.
3. `com.smartreservation.api.BackendApiApplication`: the REST gateway on port `8080`.

Environment variables with defaults: `SRMS_DB_URL`, `SRMS_DB_USER`, `SRMS_DB_PASSWORD`, `SRMS_ARTEMIS_URL`, `SRMS_ARTEMIS_USER`, `SRMS_ARTEMIS_PASSWORD`, `SRMS_RMI_HOST`, `SRMS_JWT_SECRET` (set this to a long random value outside development).

### 3. Start the web interface

```bash
cd frontend
npm install
npx ng serve --proxy-config proxy.conf.json
```

Open `http://localhost:4200`. The proxy forwards `/api` to the gateway.

### 4. Build and test

```bash
mvn -B verify
```

The concurrency tests need PostgreSQL. Without it they are skipped, not failed, and the output says so.

## Creating an administrator

New accounts are always members. To make someone an administrator, run this once, as the operator of the system:

```bash
docker exec srms-postgres psql -U srms -d srms -c "UPDATE users SET role='ADMIN' WHERE email='you@example.com';"
```

The user must log out and back in, because the role is stored in the token.

## API overview

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | public | Create a member account (with a category) |
| POST | `/api/auth/login` | public | Get a token |
| GET | `/api/resources` | public | List resources (filters: type, minCapacity, location, text, status) |
| GET | `/api/reservations/free-seats` | public | Seats free for a period |
| GET | `/api/reservations/availability` | public | Whether any seat is free for a period |
| POST | `/api/reservations` | member | Book (`seats` optional, default 1) |
| GET | `/api/reservations/mine` | member | My bookings |
| DELETE | `/api/reservations/{id}` | owner or admin | Cancel |
| GET | `/api/reservations/by-resource/{id}` | member | Bookings of a resource, names hidden from others |
| GET | `/api/activity` | member (own) or admin (all) | Recent bookings and cancellations |
| GET | `/api/admin/reservations` | admin | Every booking |
| POST, PUT, PATCH | `/api/resources...` | admin | Create, edit, change status |

Errors use one format: `{ status, error, message, timestamp }`.

## Testing

| Test | What it proves |
|---|---|
| `SerializationRoundTripTest` | Every object crossing RMI survives Java serialization |
| `RemoteContractTest` | Every remote method declares `RemoteException` |
| `ReservationConcurrencyTest` | 20 threads, one single-seat room: exactly one winner |
| `ReservationConcurrencyTest` (shared) | A 3-seat room accepts 2 seats, refuses 2 more, then accepts the last seat |

Manual end-to-end checks were run with PowerShell and `curl` against the running gateway, covering login, role checks (`403` for members on admin endpoints), privacy in bookings, the `503` after the core stops and recovery after it restarts, and durable notification delivery after the subscriber was offline.

## Known limitations

These are deliberate scope decisions, and they are the first things to improve:

- **Publishing is not transactional with the database commit.** If the broker is down when a booking is made, the booking is saved but its event is lost (the server logs a warning). The fix is a transactional outbox table relayed to the broker.
- **The RMI client has no retry or timeout policy.** It drops the cached stub after a failure and reports `503`, but it does not retry the call.
- **Updating a reservation is not implemented.** The contract method exists and returns a clear message.
- **Continuous integration skips the database tests**, because the runner has no PostgreSQL. They run locally against the Docker database.
- **The broker image is Artemis 2.44.0 and the client library is 2.53.0.** They work together in our tests, but the versions should be aligned.
- **The browser stores the token in local storage.** It is acceptable for a demo, but production should use HTTP-only cookies.
- **No notification email is sent.** The notification service composes the message and prints it. Sending email is a simulated step.

## Future work

- Transactional outbox for events
- Retries and timeouts in the RMI client
- Reservation update, and an admin page to promote members
- Email delivery through the notification service
- Calendar view and a notification bell in the interface

## Authors

Amal Jar El Afia (Hope), for the Distributed Systems course.
