# Menassa API (SQLite)
Java 21 / Spring Boot 3.5.6 REST API used by the Windows Swing client.
## Local run
```bash
export ADMIN_EMAIL=admin@example.com
export ADMIN_PASSWORD='use-a-unique-password-at-least-12-characters'
mvn spring-boot:run
```
SQLite is created at `./data/menassa.db`. Set `DB_URL=jdbc:sqlite:/absolute/path/menassa.db` to choose another location.
## First administrator
On the first start, the service creates an administrator only when both `ADMIN_EMAIL` and `ADMIN_PASSWORD` are configured. No built-in production password is shipped.
## API
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET/POST /api/subjects`
- `GET/POST /api/exams`
- `POST /api/exams/{id}/publish`
- `GET /api/results`
The desktop client uses bearer session tokens. Deploy behind HTTPS and use a persistent disk for the SQLite database; ephemeral container storage will lose data on restart/redeploy.
