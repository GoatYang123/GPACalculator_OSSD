# GPA Calculator OSSD

By Yang Goat

A Java console grade tracker and an independent Spring Boot server for OSSD courses. Despite the project name, it calculates a weighted percentage and an OSSD level, not a 4.0 GPA. The console version remains available in `src/`; the server version is self-contained in `server/`.

## What changed

Every assessment now has its **own manually entered weight**. Quizzes, Assignments, Projects, Tests and one Final Exam are separate categories. The program no longer asks for one total weight per category.

- Add 1–100 named assessments as you learn about them; the whole course does not need to be planned up front.
- Enter a separate weight for every item; the planned total can be below, but never above, **100%**.
- Enter scores from **0–100**, with up to two decimal places.
- Leave an upcoming score blank. A blank is not zero; a real zero must be entered as `0`.
- Calculate the current weighted grade using completed items only.
- Predict the required weighted average on all remaining work and warn when a target is impossible.
- Modify scores, edit all weights, change the target, show, sort and search assessments.
- Save and reload the complete course safely through `course-grades.tsv`.

## Run locally

Requires **JDK 17 or newer**. No dependencies or IDE are required.

```bash
javac -encoding UTF-8 -d out src/*.java
java -cp out Main
```

On Windows, use the same commands in Command Prompt or PowerShell. To run the self-tests:

```bash
java -cp out GradeCalculatorSelfTest
```

## Run the server version

Requires **JDK 17+** and **Maven 3.9+**. The server has no song-request, voting or administration features.

1. Copy `server/students.example.txt` to `server/students.txt`. Replace the example with real students, one `Student name|PBKDF2 password hash` entry per line. Plaintext passwords and name-only lines are rejected at startup. Keep the real credential file private; it is ignored by Git.
2. Give every student an independent strong password of 8–200 characters. After `mvn package`, generate each credential in an interactive terminal from `server/`; the tool never accepts a password as a command-line argument:

   ```bash
   java -cp target/classes gpa.calculator.PasswordHashTool
   ```

   Paste only the printed `name|hash` line into `students.txt`. The password in `students.example.txt` is documentation-only and must not be used in production.
3. For local HTTP development only, explicitly set `GPA_REQUIRE_HTTPS=false` and `SESSION_COOKIE_SECURE=false`, then run `mvn spring-boot:run` and open `http://localhost:7100/`.
4. Every student signs in with both name and password before calculating. Selecting **Save to server** stores the course; saved courses can be reloaded, updated or permanently deleted after confirmation.

Build and test:

```bash
cd server
mvn clean test
mvn package
java -jar target/gpa-calculator.jar
```

The server stores grades in H2 under `server/data/` by default. Each course is keyed by the student's HMAC-SHA-256 identity hash and normalized subject name, so students cannot list, load, overwrite or delete one another's grades. Passwords use PBKDF2WithHmacSHA256 with a unique random salt and 210,000 iterations. Only the salted hash is stored; the session and API responses do not contain the password. Unknown names also perform a dummy hash verification, and failed logins return the same error.

Every GPA calculation, list, load, save and delete endpoint requires a server-validated student session. All authenticated writes, including calculation, also require CSRF validation. Production defaults require HTTPS, use Secure/HttpOnly/SameSite=Strict session cookies and send HSTS on secure responses. HTTP requests receive status 426 instead of a redirect built from the untrusted Host header.

For production, keep `GPA_REQUIRE_HTTPS=true` and `SESSION_COOKIE_SECURE=true`. Terminate TLS at a trusted reverse proxy and pass the original protocol using Spring's forwarded-header support, or configure native TLS. Do not expose this application directly to untrusted clients with forwarded-header trust enabled. Set `GPA_STUDENTS_FILE`, `GPA_DATA_DIR`, `GPA_HASH_SECRET` (a high-entropy value of at least 32 characters), `GPA_DB_PASSWORD` and `SERVER_PORT` as appropriate. Back up the data directory and hash secret together. At `hbicdg.xin`, GPA is integrated into the existing Campus service, while its student sessions and `/api/gpa/auth/*` endpoints remain separate from the song-request authentication flow.

Server API:

- `POST /api/gpa/auth/student/login`: authenticate name and password; the response never includes the password.
- `GET /api/gpa/auth/session`, `POST /api/gpa/auth/logout`: GPA-specific session management and CSRF token retrieval.
- `POST /api/gpa/calculate`: authenticated calculation and remaining-grade forecast; CSRF required.
- `GET /api/gpa/courses`, `GET /api/gpa/course?subject=...`: list or load only the signed-in student's courses.
- `PUT /api/gpa/course`: save or update one of the signed-in student's courses; CSRF required.
- `DELETE /api/gpa/course?subject=...`: delete only that student's selected course; CSRF required.

## Privacy and deletion

The calculator page displays a bilingual privacy notice before the grade form. It explains that names and passwords authenticate students, while assessment data supports calculation and optional course storage. Saved grades reside in the H2 database on the server hosting the site; the GPA credential file contains only salted password hashes. Production traffic requires HTTPS. For initial credential distribution, the administrator separately keeps the generated initial passwords in a root-only server file, as disclosed in the page notice.

A student can permanently delete a selected course from the active database by signing in, selecting it and confirming **Delete**. This cannot be undone. Copies in existing backups may remain until backup rotation. Students can ask the site administrator to delete their account and all associated grades; no password should be included in that request.

## Calculation rules

Current grade:

```text
sum(completed score × item weight) / sum(completed item weights)
```

Upcoming and not-yet-planned items do not reduce the current grade. Target prediction covers the whole course, including weight you have not planned yet:

```text
required remaining average =
(target × 100 − earned weighted points) / remaining weight
```

The program reports when the target is already secured or mathematically impossible. It also shows the maximum possible final grade.

| Current average | OSSD level |
| --- | --- |
| 80 or higher | 4 |
| 70 to less than 80 | 3 |
| 60 to less than 70 | 2 |
| 50 to less than 60 | 1 |
| Less than 50 | R |

## Error handling

Invalid numbers, out-of-range scores or weights, excess decimal places, duplicate names, multiple final exams, missing completed scores and weight totals above 100% are rejected with a clear message. File loading validates the entire file before replacing the current course, so a damaged file does not partially overwrite in-memory data.

## Main files

- `src/Main.java`: console menu.
- `src/Assessment.java`: one assessment and its category.
- `src/Course.java`: validation, weighted calculation and target forecast.
- `src/DataProcessing.java`: input parsing, display, sorting and search.
- `src/DataModify.java`: setup, editing and atomic file persistence.
- `src/GradeCalculatorSelfTest.java`: dependency-free calculation and validation tests.
