# GPA Calculator OSSD

By Yang Goat

This is my ICS3U final project. It is a grade tracker for one OSSD course. I made it because students can see their marks, but it is not always easy to know their current weighted average or how far they are from their target.

Even though the project is called GPA Calculator, it calculates a percentage and an OSSD level, not a 4.0 GPA.

## What the program can do

- Ask for a subject and the weights of quizzes, assignments, tests, and the final exam.
- Save quiz, assignment, and test marks.
- Calculate the current weighted average and OSSD level.
- Show, change, delete, sort, and search marks.
- Search for a mark or for all marks in a level.
- Estimate the average needed over the next five quizzes, assignments, or tests to reach a target.
- Reload marks from text files.

## Main files

- `src/Main.java`: starts the program and shows the main menu.
- `src/DataProcessing.java`: calculates grades and levels, and handles displaying, sorting, and searching.
- `src/DataModify.java`: handles setup, adding, changing and deleting marks, and reading or writing files.
- `quizgrades.txt`: saves quiz marks.
- `testgrades.txt`: saves test marks.
- `AssignmentGrades.txt`: saves assignment marks.

Each text file has one mark on each line. The files included with the project contain example marks, which can be replaced.

## How to run it

I ran this project in IntelliJ IDEA with OpenJDK 27.

1. Open the project in IntelliJ IDEA.
2. Select OpenJDK 27 as the project SDK.
3. Run `src/Main.java`.
4. Enter the course information and choose whether to type marks or load them from the text files.
5. Use the numbers in the menu to choose an option.

The text files should be in the working directory used to run the program. This is normally the project folder.

## How the grade is calculated

The program first finds the average of each category. It then uses the category weights to calculate the current weighted average.

If a category has no marks yet, it is not counted. The final exam is also not counted when its score is entered as `0`, which means the exam has not been taken.

| Current average | Level |
| --- | --- |
| 80 or higher | 4 |
| 70 to less than 80 | 3 |
| 60 to less than 70 | 2 |
| 50 to less than 60 | 1 |
| Less than 50 | R |

For the target estimate, the program looks at one category at a time and assumes that there will be five more marks in that category.

## Extra browser version

`src/index.html` is a separate browser version of the grade tracker. It can be opened directly in a browser and saves its own data there. It is not needed to run the Java program and is not part of the assignment README.

## Current limits

- The program tracks one subject at a time.
- Each category can hold up to 1,000 marks.
- A final exam score of `0` means “not taken,” so a real score of zero cannot be entered separately.
- Text files should contain whole-number marks only.
- Reloading a shorter file may leave old marks in memory.
