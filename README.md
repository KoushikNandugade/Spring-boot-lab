# DevConnect | Spring Boot Lab 01

**Group C** · Developer and Project REST APIs
Starter repository [DevConnectGroupC](https://github.com/ayushsharmasst/DevConnectGroupC).

## Local setup

Use Java 17 or later and a running PostgreSQL server. From a PostgreSQL admin account, create a local login and database. The first command prompts for a password.

```bash
createuser -P devconnect_c
createdb -O devconnect_c devconnectc
```

Set the connection environment variables in the terminal you use to run the app. Replace the password placeholder with the password you chose.

```bash
export DB_URL='jdbc:postgresql://localhost:5432/devconnectc'
export DB_USERNAME='devconnect_c'
export DB_PASSWORD='<local password>'
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd` and set the same variables in PowerShell or Command Prompt. The API runs at `http://localhost:8080`. Hibernate creates or updates the schema on startup and preserves the data when the app stops.

After the first startup, use `psql -h localhost -U devconnect_c -d devconnectc` to add sample entries to the existing skill catalog. Use the returned IDs in developer skill and project tech stack requests.

```sql
INSERT INTO skills (name, category)
VALUES ('Java', 'Language'), ('Spring Boot', 'Framework')
ON CONFLICT (name) DO NOTHING;

SELECT id, name FROM skills WHERE name IN ('Java', 'Spring Boot');
```

## Endpoints

| Method | Developer route | Project route |
| --- | --- | --- |
| POST | `/api/v1/developers` | `/api/v1/projects` |
| GET | `/api/v1/developers` | `/api/v1/projects` |
| GET | `/api/v1/developers/{id}` | `/api/v1/projects/{projectId}` |
| PUT | `/api/v1/developers/{id}` | `/api/v1/projects/{projectId}` |
| PATCH | `/api/v1/developers/{id}` | `/api/v1/projects/{projectId}` |
| GET | `/api/v1/developers/search?skill=Java` | `/api/v1/projects/search?skill=Java` |
| GET |  | `/api/v1/projects/developer/{developerId}` |

Skill search is an exact, case-insensitive match. Projects can match a skill label or a catalog skill in their tech stack. The developer-project lookup includes projects the developer owns or belongs to, with each project returned once.

POST returns `201`. Successful reads and updates return `200`. Empty collections and searches return `200` with `[]`. Missing resource or relationship IDs return `404`. Invalid request fields return `400`. A duplicate developer email, phone number, or project membership returns `409`.

## JSON contracts

| Module | Required on POST and PUT | Optional writable fields | Server-managed response fields |
| --- | --- | --- | --- |
| Developer | `name`, `email`, `phoneNumber` (e.g. `+91-9876543210`), `bio`, `yearsOfExperience` (number from 0 to 60) | `city`, `githubUrl`, `linkedInUrl` (strings), `skillIds` (array of catalog IDs) | `id`, `createdAt`, `updatedAt` |
| Project | `projectTitle`, `projectDescription` (strings), `projectOwnerId` (existing developer ID) | `gitHubUrl` (string), `skills` (array of text labels), `techStackIds` (array of catalog IDs), `memberIds` (array of existing developer IDs) | `projectId`, `projectCreatedAt` |

Single and list responses include the writable fields plus the listed server-managed fields. Relationships are represented by IDs. Project members are stored through `ProjectMember`. New memberships have the `MEMBER` role, and retained memberships keep their role and join date.

POST and PUT accept the same complete payload. PUT replaces writable fields and keeps the record ID and creation timestamp. Omitted or null optional strings become null, and omitted or null optional arrays become empty. PATCH applies only non-null input fields. Omitted fields and explicit nulls leave their values unchanged. Pass `[]` to clear a collection. To clear an optional string, use PUT with that string omitted or null.

## API verification

Use a local test database because the checklist creates developer and project records. Seed the two skills above, then substitute their IDs below. The script uses Python 3 and the standard library.

```bash
python3 scripts/verify_api.py --java-id 1 --spring-id 2 --state /tmp/devconnect-check.json
```

Stop and restart the application with the same database, then run:

```bash
python3 scripts/verify_api.py --after-restart --state /tmp/devconnect-check.json
```

The checklist covers create, list, retrieve, PUT and PATCH for both modules, matching and nonmatching skill searches, owner and member lookups, invalid and unknown IDs, conflicts, rollback on failed relationship updates, DTO field names, and persisted responses after restart. The Spring context test can also be run with `./mvnw test` while PostgreSQL is available.

Verification passed on PostgreSQL 17.12. The Maven build passed its Spring context test, and the HTTP checklist passed 42 requests before restart and four after restarting both the app and PostgreSQL.
