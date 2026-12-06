# Demo video script (2 to 3 minutes)

Record at 1080p, with the browser, the IntelliJ Run window and the PowerShell test window visible. Keep the VM running in the background.

| Time | On screen | What to say |
|---|---|---|
| 0:00 to 0:15 | Repository page on GitHub, README architecture diagram | "Smart Reservation is a distributed system for shared workspaces. Java RMI, JNDI, JMS and a Spring Boot gateway." |
| 0:15 to 0:35 | IntelliJ: `RmiServerMain` and `NotificationServiceMain` starting, the gateway starting | "The core service binds its objects in an RMI registry. Clients find them by name through JNDI. The notification service subscribes to a durable JMS topic." |
| 0:35 to 0:55 | Browser: catalogue at `/`, filter chips, search | "Anyone can browse workspaces and check free seats. Booking needs a login." |
| 0:55 to 1:20 | Sign up as a new member, then book a slot | "Sign-up always creates a member. The booking takes the identity from the signed token, never from the form." |
| 1:20 to 1:35 | Notification console shows `RESERVATION_CREATED` | "The core publishes the event after the database commit. The subscriber receives it asynchronously." |
| 1:35 to 1:55 | Second browser window, other member: the slot is shown without a name | "Other members see when a workspace is taken, but not who booked it. Privacy is enforced by the gateway." |
| 1:55 to 2:15 | Admin login, dashboard and All reservations | "Administrators see every booking and the activity feed. A member gets 403 on the same endpoint." |
| 2:15 to 2:35 | PowerShell: book beyond capacity, get 409 with seats left | "Capacity is enforced under a row lock. The request is refused and the message says how many seats remain." |
| 2:35 to 2:50 | Stop the RMI server, refresh the page (503), restart it (200) | "If the core is down, the gateway reports 503 and recovers automatically when it returns." |
| 2:50 to 3:00 | GitHub: CI green, README | "The code, the tests and the known limitations are in the repository. Thank you." |

## Before recording

1. Run `docker compose ps` and check PostgreSQL is `healthy`.
2. Start the three Java services and `ng serve`, then log in once so the token is fresh.
3. Make sure the test workspaces exist and one member account is ready.
4. Close notifications and other windows.

## Jury questions to prepare

- **Why RMI and JMS together?** RMI answers the questions that need an answer now. JMS announces facts that others may react to, without making the booking wait.
- **What happens if the broker is down?** The booking is saved, the event is lost, and the server logs a warning. The outbox pattern is the planned fix.
- **How do you prevent double booking?** The resource row is locked, the seats already booked for the period are summed, and the request is refused if it does not fit. The test runs 20 concurrent threads.
- **Why is the role not in the sign-up form?** Anyone could choose admin. Administrators are promoted by the operator.
- **Why JNDI?** So no host, port or object address is hard-coded. The registry and the broker are looked up by logical name.
- **What is the weakest part?** The publish is not transactional, and the RMI client does not retry. Both are listed in the README.