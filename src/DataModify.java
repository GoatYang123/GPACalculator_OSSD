/**
 * This program is used to allow users to add and delete data
 * All related functions are included in this package
 */

import static java.lang.IO.println;
import java.util.Scanner;
import java.io.PrintWriter;
import java.io.FileWriter;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class DataModify {
	//Basic information input
	public record BasicInfo(String subject, int quizPercent, int assignmentPercent, int testPercent,
							int finalExamPercent, int finalExamScore, int tagetPercent) {}
	public static BasicInfo BasicInforInput() {
		Scanner sc = DataProcessing.sc;

		//ASK some basic question to start
		println("which subject that you take and want to calculate?");
		String subject = sc.nextLine();

		int quizPercent;
		int assignmentPercent;
		int testPercent;
		int finalExamPercent;
		long totalPercent;
		while (true) {
			println("What is the Quiz total percentage?(EX: 20%)");
			quizPercent = DataProcessing.readInt();

			println("What is the Assignment/Project total percentage?(EX: 30%)");
			assignmentPercent = DataProcessing.readInt();

			println("What is the Test total percentage?(EX: 20%)");
			testPercent = DataProcessing.readInt();

			println("What is the FinalExam percentage?(EX: 30%)");
			finalExamPercent = DataProcessing.readInt();

			// Every weight must be valid, and all four weights must total exactly 100%
			totalPercent = (long) quizPercent + assignmentPercent + testPercent + finalExamPercent;
			if (quizPercent < 0 || quizPercent > 100
					|| assignmentPercent < 0 || assignmentPercent > 100
					|| testPercent < 0 || testPercent > 100
					|| finalExamPercent < 0 || finalExamPercent > 100) {
				println("Warning: each percentage must be between 0 and 100. Please enter the percentages again");
			} else if (totalPercent != 100) {
				println("Warning: total is " + totalPercent + "%, The total must equal 100%. Please enter the percentages again");
			} else {
				break;
			}
		}

		int finalExamScore;
		while (true) {
			println("Have you taken the Final Exam? Enter your score (1-100), or 0 if not yet:");
			finalExamScore = DataProcessing.readInt();
			if (finalExamScore >= 0 && finalExamScore <= 100) {
				break;
			}
			println("the range is from 0 - 100! try again");
		}

		int tagetPercent;
		while (true) {
			println("What is you taget? (EX: 85%,type 85)");
			tagetPercent = DataProcessing.readInt();
			if (tagetPercent >= 0 && tagetPercent <= 100) {
				break;
			}
			println("the range is from 0 - 100! try again");
		}

		return new BasicInfo(subject, quizPercent, assignmentPercent,
				testPercent, finalExamPercent, finalExamScore, tagetPercent);
	}

	//Input the grades for each category
	public static void InputData(int[] quizPercentarray, int[] testPercentarray, int[] assignmentPercentarray) {
	Scanner sc = DataProcessing.sc;

	//Quiz added
	println("Enter your quiz grades one by one (1-100). Enter 0 when done:");
	int count = 0;
	while (true) {
		println("Quiz grade " + (count + 1) + " (or 0 to stop):");
		int a1 = DataProcessing.readInt();
		if (a1 == 0) {
			break;
		}
		if (a1 < 1 || a1 > 100) {
			println("the range is from 1 - 100! try again");
			continue;
		}
		if (count >= quizPercentarray.length) {
			println("reach the maximum number of quiz grades: " + quizPercentarray.length);
			break;
		}
		quizPercentarray[count] = a1;
		count++;
	}
	writeBack("quizgrades.txt", quizPercentarray);
	//Test Added
	println("Enter your test grades one by one (1-100). Enter 0 when done:");
	count = 0;
	while (true) {
		println("Test grade " + (count + 1) + " (or 0 to stop):");
		int a2 = DataProcessing.readInt();
		if (a2 == 0) {
			break;
		}
		if (a2 < 1 || a2 > 100) {
			println("the range is from 1 - 100! try again");
			continue;
		}
		if (count >= testPercentarray.length) {
			println("reach the maximum number of test grades: " + testPercentarray.length);
			break;
		}
		testPercentarray[count] = a2;
		count++;
	}
	writeBack("testgrades.txt", testPercentarray);
	//Assignment Added
	println("Enter your assignment grades one by one (1-100). Enter 0 when done:");
	count = 0;
	while (true) {
		println("Assignment grade " + (count + 1) + " (or 0 to stop):");
		int a2 = DataProcessing.readInt();
		if (a2 == 0) {
			break;
		}
		if (a2 < 1 || a2 > 100) {
			println("the range is from 1 - 100! try again");
			continue;
		}
		if (count >= assignmentPercentarray.length) {
			println("reach the maximum number of assignment grades: " + assignmentPercentarray.length);
			break;
		}
		assignmentPercentarray[count] = a2;
		count++;
	}
	writeBack("AssignmentGrades.txt", assignmentPercentarray);
	}

	//Let the user modify a grade and save it back to the file
	public static void ModifyData(int[] quizPercentarray, int[] testPercentarray, int[] assignmentPercentarray) {
		Scanner sc = DataProcessing.sc;
		modifyGrade("Quiz", quizPercentarray, countEntered(quizPercentarray), sc, "quizgrades.txt");
		modifyGrade("Test", testPercentarray, countEntered(testPercentarray), sc, "testgrades.txt");
		modifyGrade("Assignment", assignmentPercentarray, countEntered(assignmentPercentarray), sc, "AssignmentGrades.txt");
	}
	private static int countEntered(int[] array) {
		int count = 0;
		for (int i = 0; i < array.length; i++) {
			if (array[i] != 0) {
				count++;
			}
		}
		return count;
	}
	private static void modifyGrade(String name, int[] array, int count, Scanner sc, String fileName) {
		if (count <= 0) {
			println(name + ": no grades yet.");
			return;
		}
		println(name + " grades:");
		for (int i = 0; i < count; i++) {
			println(name + " " + (i + 1) + " : " + array[i]);
		}
		println("Which " + name + " do you want to modify? (1-" + count + "), or 0 = I don't change this one");
		int choice = DataProcessing.readInt();
		if (choice >= 1 && choice <= count) {
			int newGrade;
			while (true) {
				println("Enter the new grade (1-100):");
				newGrade = DataProcessing.readInt();
				if (newGrade >= 1 && newGrade <= 100) {
					break;
				}
				println("the range is from 1 - 100! try again");
			}
			array[choice - 1] = newGrade;
			println(name + " " + choice + " updated to " + newGrade);

			try {
				PrintWriter writer = new PrintWriter(new FileWriter(fileName));
				for (int i = 0; i < count; i++) {
					writer.println(array[i]);
				}
				writer.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		} else {
			println("No modification.");
		}
	}

	//Read grades from the files into the arrays (reload)
	public static void LoadFromFile(int[] quizPercentarray, int[] testPercentarray, int[] assignmentPercentarray) {
		loadArray("quizgrades.txt", quizPercentarray);
		loadArray("testgrades.txt", testPercentarray);
		loadArray("AssignmentGrades.txt", assignmentPercentarray);
		println("Grades reloaded from files.");
	}
	private static void loadArray(String fileName, int[] array) {
		int[] loaded = new int[array.length];
		try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
			String line;
			int i = 0;
			while ((line = reader.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty()) {
					continue;
				}
				if (i >= loaded.length) {
					println("file " + fileName + " contains more than " + loaded.length + " grades; previous data was kept");
					return;
				}
				try {
					int grade = Integer.parseInt(line);
					if (grade < 1 || grade > 100) {
						println("file " + fileName + " contains a grade outside 1-100; previous data was kept");
						return;
					}
					loaded[i] = grade;
					i++;
				} catch (NumberFormatException e) {
					println("file " + fileName + " contains a non-numeric row; previous data was kept");
					return;
				}
			}
		} catch (IOException e) {
			println("read " + fileName + " fail: " + e.getMessage() + "; previous data was kept");
			return;
		}
		// Commit only after the entire file has been validated; empty files clear old data
		System.arraycopy(loaded, 0, array, 0, array.length);
	}

	//Delete the grade selected by the user
	public static void DataDelete(int[] quizPercentarray, int[] testPercentarray, int[] assignmentPercentarray) {
		Scanner sc = DataProcessing.sc;

		println("1. Delete ALL grades");
		println("2. Delete an Assignment grade");
		println("3. Delete a Test grade");
		println("4. Delete a Quiz grade");

		int option = DataProcessing.readInt();

		switch (option) {
			case 1:
				clearArray(quizPercentarray);
				clearArray(testPercentarray);
				clearArray(assignmentPercentarray);
				writeBack("quizgrades.txt", quizPercentarray);
				writeBack("testgrades.txt", testPercentarray);
				writeBack("AssignmentGrades.txt", assignmentPercentarray);
				println("All grades deleted.");
				break;
			case 2:
				deleteOne("Assignment", assignmentPercentarray, sc, "AssignmentGrades.txt");
				break;
			case 3:
				deleteOne("Test", testPercentarray, sc, "testgrades.txt");
				break;
			case 4:
				deleteOne("Quiz", quizPercentarray, sc, "quizgrades.txt");
				break;
			default:
				println("Invalid option.");
		}
	}
	private static void clearArray(int[] array) {
		for (int i = 0; i < array.length; i++) {
			array[i] = 0;
		}
	}
	private static void deleteOne(String name, int[] array, Scanner sc, String fileName) {
		int count = countEntered(array);
		if (count == 0) {
			println(name + ": no grades yet.");
			return;
		}
		println(name + " grades:");
		for (int i = 0; i < count; i++) {
			println(name + " " + (i + 1) + " : " + array[i]);
		}
		println("Which " + name + " do you want to delete? (1-" + count + "), or 0 = cancel");
		int choice = DataProcessing.readInt();
		if (choice >= 1 && choice <= count) {
			int idx = choice - 1;
			// Shift the following grades forward to fill the deleted position
			for (int i = idx; i < count - 1; i++) {
				array[i] = array[i + 1];
			}
			array[count - 1] = 0;
			println(name + " " + choice + " deleted.");
			writeBack(fileName, array);
		} else {
			println("No deletion.");
		}
	}
	private static void writeBack(String fileName, int[] array) {
		try {
			PrintWriter writer = new PrintWriter(new FileWriter(fileName));
			int count = countEntered(array);
			for (int i = 0; i < count; i++) {
				writer.println(array[i]);
			}
			writer.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}




