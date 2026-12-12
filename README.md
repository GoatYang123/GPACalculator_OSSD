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

1. Copy `server/students.example.txt` to `server/students.txt` and replace its contents with the real roster, one student name per line. Keep the real roster private; it is ignored by Git.
2. From `server/`, run `mvn spring-boot:run` and open `http://localhost:7100/`.
3. Students can calculate as guests. To save grades, a student signs in with a name on the roster, then selects **Save to server**. Saved courses can be reloaded, updated or permanently deleted after confirmation.

Build and test:

```bash
cd server
mvn clean test
mvn package
java -jar target/gpa-calculator.jar
```

The server stores grades in H2 under `server/data/` by default. Each course is keyed by the student's HMAC-SHA-256 identity hash and normalized subject name, so students cannot list, load, overwrite or delete one another's grades. Session cookies and CSRF checks protect saved-grade changes; guest calculation does not create saved data.

For deployment, set `GPA_STUDENTS_FILE`, `GPA_DATA_DIR`, `GPA_HASH_SECRET` (at least 32 characters), `GPA_DB_PASSWORD`, `SESSION_COOKIE_SECURE=true` and `SERVER_PORT` as appropriate. Back up the data directory and hash secret together. The current `hbicdg.xin` deployment remains separate until explicitly migrated.

Server API:

- `POST /api/gpa/calculate`: public calculation and remaining-grade forecast.
- `POST /api/auth/student/login`, `GET /api/auth/session`, `POST /api/auth/logout`: student session management.
- `GET /api/gpa/courses`, `GET /api/gpa/course?subject=...`: list or load the signed-in student's courses.
- `PUT /api/gpa/course`: save or update one of the signed-in student's courses.
- `DELETE /api/gpa/course?subject=...`: delete only that student's selected course.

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
