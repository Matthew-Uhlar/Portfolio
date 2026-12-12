# Project Pilot

[Watch the construction walkthrough](https://matthew-uhlar.github.io/Portfolio/demos/ai-project-management-assistant-demo.mp4) · [Spring Boot API](spring-api/src/main/java/pilot) · [Integration tests](spring-api/src/test/java/pilot)

Project Pilot connects field requests, site inspections and sprint planning. The current edition uses **Java 21, Spring Boot 3, Spring Security, PostgreSQL, React and TypeScript**. Eastlake Commons is a fictional office fit-out. All people, dates and tasks in the recording are sample data.

![Project Pilot walkthrough](https://raw.githubusercontent.com/Matthew-Uhlar/Portfolio/main/demos/ai-project-management-assistant-demo.gif)

## Run locally

Run `docker compose up --build` and open http://localhost:5173. The initial build runs the API tests. The API listens on localhost:8080. The sandbox uses demo accounts and a temporary JWT signing key. Keep it local and use synthetic records only.

| Role | Email | Password | Permissions |
| --- | --- | --- | --- |
| Planner | admin@example.com | Admin123! | Create and move work |
| Team member | member@example.com | Member123! | Move existing work |

1. Check open work by owner and review the critical duct clearance request.
2. Drag a card into review or use its stage menu. The API saves the change and activity entry in one transaction.
3. Add a field request in Backlog and promote it to the sprint. Return to Overview to see the changes.
4. Use the assistant for draft stories, risk checks and sprint summaries. The default runs locally. Setting ANTHROPIC_API_KEY sends the feature idea to Claude for story drafts. Reports stay local. If the model fails validation the local planner supplies a draft.

## Engineering notes

- Run `mvn -f spring-api/pom.xml verify` with JDK 21. MockMvc tests cover access control, invalid moves, event history, creation and risk checks with H2. Compose uses PostgreSQL.
- Run `cd frontend && npm install && npm run build` for the TypeScript build.
- The sample models one project and one sprint. Its PostgreSQL tables are separate from the original .NET version. No historical data is migrated. The previous backend and Azure scripts remain for reference and are outside the Spring startup path.
