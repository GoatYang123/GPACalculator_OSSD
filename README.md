# GPA Calculator OSSD

By Yang Goat

A local Java console grade tracker for one OSSD course. Despite the project name, it calculates a weighted percentage and an OSSD level, not a 4.0 GPA.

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
