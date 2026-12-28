# CareDesk · Healthcare Management System

CareDesk is a clinic scheduling and record management project built with **Java 17, Spring Boot, Hibernate and MySQL**. A browser dashboard and 15 REST endpoints use the same transactional service. An embedded H2 database makes the demo easy to run.

![CareDesk overview showing a daily schedule, weekly visit counts and doctor directory](docs/overview.png)

**Demo only.** Use fictional records. There is no sign-in, role-based access, encryption of the local database or clinical audit log. Keep it on your computer. Do not use it for real patient data or expose it to the public internet.

## Start in a few minutes

Install JDK 17 or 21, then open a terminal in the folder containing `pom.xml`. The included Maven Wrapper downloads Maven and project dependencies on the first build. No Node.js installation is needed.

**Windows** — Double-click `start-windows.cmd` or run these commands in PowerShell.

```powershell
.\mvnw.cmd clean package
java -jar .\target\caredesk.jar
```

**macOS or Linux**

```sh
sh start.sh
```

Open [CareDesk on localhost](http://127.0.0.1:8080/) after startup. Stop with Ctrl+C. The default database is saved in `data/` under the working directory. Start the app from the same folder to keep using those records.

If you have the prebuilt ZIP, extract it and run `java -jar caredesk.jar` from its folder with Java 17 or 21. The prebuilt Windows launcher starts the same JAR.

## Try the workflow

1. Open **Patients → Add patient**. Use a fictional name, for example Demo User, a past birth date and phone number `0000000101`.
2. Select the patient's name, choose **New appointment**, pick a doctor, choose a free time and enter a reason.
3. Open **Appointments** and search for the patient. Open the visit and change the status to **Completed** or **Cancelled**.
4. Reopen the patient or doctor profile to see the visit. Cancelled visits stay in the history and their time slots become available.
5. On **Overview**, select a bar to see a different day. Select the date between the arrows to return to today.

The first empty database is populated with 18 fictional patients, 6 doctors and a sample schedule around the launch date. The schedule is stored, so it does not move to the current day after a restart. Set `DEMO_DATA=false` before the first launch for an empty clinic. The seed runs only if both directories are empty at startup.

## Run with MySQL

### Option 1 · Docker Compose

Copy `.env.example` to `.env`. Set `DB_PASSWORD` to a non-empty local password. Keep this file out of Git. Then run the following commands.

```sh
docker compose up --build
# Stop later, keeping the database volume
docker compose down
```

The app binds to [127.0.0.1:8080](http://127.0.0.1:8080/) on the host. MySQL remains within the Compose network. Change `PORT` in `.env` if 8080 is taken. The password initializes the database on first use, so editing the file later does not rotate an existing database password.

### Option 2 · MySQL Workbench or local MySQL 8.4

Run [the setup SQL](docs/mysql-setup.sql) once as a local administrator. Copy the generated password from the result. In PowerShell, from the project folder, run the following.

```powershell
.\mvnw.cmd clean package
$env:DB_USERNAME = "care"
$env:DB_PASSWORD = Read-Host "Enter local MySQL password"
java -jar .\target\caredesk.jar --spring.profiles.active=mysql
```

The MySQL profile defaults to `127.0.0.1:3306/caredesk`. Override `DB_HOST`, `DB_PORT` or `DB_NAME` as needed. The MySQL profile reads the process environment. Only Docker Compose loads `.env` automatically. Flyway creates the tables and Hibernate validates the schema. H2 and MySQL keep separate data.

## How it works

| Layer | Responsibility |
| --- | --- |
| Browser | HTML, CSS, JavaScript and Fetch. Search, filtering and weekly counts run in the browser for this small dataset. |
| Web | Three Spring MVC controllers, validated request records and consistent HTTP errors. |
| Service | Transactions, appointment rules, optimistic locking and conversion to response records. |
| Data | Spring Data JPA repositories and Hibernate. Each appointment references one patient and one doctor. |
| Schema | Flyway migration with foreign keys, unique slot constraints and a date index. |

The clinic uses 30-minute slots starting from 08:00 through 19:30 in Asia/Kolkata time. Historical visits are allowed. Completed and scheduled visits reserve the slot. The database enforces a unique combination of doctor, start time and occupancy, with a second constraint for patients. A cancelled row has a null occupancy marker. This lets another booking reuse the slot and preserves the cancelled visit.

A doctor or patient with any appointment history cannot be deleted until those visits are removed. The UI supplies each record's version on updates so stale forms receive HTTP 409. Deleting an appointment permanently removes it.

## API and verification

See the [API guide](docs/API.md) for all 15 routes, JSON examples and errors. Import [the Postman collection](docs/CareDesk.postman_collection.json) and run it **in order against a local demo**. Its 17 requests include two expected conflicts. It creates its own sample records and deletes those records at the end.

Run the 10 integration tests against a separate in-memory H2 database with `sh mvnw clean verify` or `.\mvnw.cmd clean verify`. For MySQL, first create `caredesk_test` using the optional lines in the setup SQL. Use the same local database credentials and run the following in PowerShell.

```powershell
$env:TEST_DB = "testmysql"
.\mvnw.cmd test
Remove-Item Env:TEST_DB
```

The MySQL tests create fictional data in `caredesk_test`. Use a dedicated test database. Tests cover the complete CRUD workflow, validation, duplicate emails, invalid dates, stale updates, cancellation, linked-record protection and two simultaneous requests for a single slot.

## Troubleshooting

- **Java version errors** — Check `java -version` and `javac -version`. Use the same JDK 17 or 21 on PATH and in JAVA_HOME.
- **Port 8080 already in use** — Run `java -jar target/caredesk.jar --server.port=8081` and open [port 8081](http://127.0.0.1:8081/).
- **Database already open** — Close the other CareDesk process using that folder. Keep the data files intact.
- **Empty schedule** — Go to Appointments and reset the filters to see dates already saved. Book a new visit for the current day if needed.

The application serves the frontend and API from the same Java process. GitHub hosts the source code. Running the backend requires a JVM.

## Credits

The dashboard uses locally bundled [DM Sans](src/main/resources/static/DM-Sans-LICENSE.txt) and [Lucide icons](src/main/resources/static/Lucide-LICENSE.txt). The Maven Wrapper includes its Apache license notice.
