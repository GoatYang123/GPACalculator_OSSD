import java.io.IOException;
import java.util.NoSuchElementException;

public class Main {
    public static void main(String[] args) {
        System.out.println("OSSD GPA Calculator - individual weight for every assessment");
        System.out.println("Quiz, Assignment, Project, Test and Final Exam are supported.");
        try {
            Course course = DataModify.BasicInforInput();
            while (true) {
                DataProcessing.showResult(course);
                System.out.println("1. Add an assessment");
                System.out.println("2. Modify a score");
                System.out.println("3. Edit all assessment weights");
                System.out.println("4. Show all assessments");
                System.out.println("5. Sort completed grades");
                System.out.println("6. Search assessments");
                System.out.println("7. Save course to file");
                System.out.println("8. Load course from file");
                System.out.println("9. Change target");
                System.out.println("10. Exit");
                int option = DataProcessing.readInt("Choose an option: ", 1, 10);
                try {
                    switch (option) {
                        case 1 -> course = DataModify.AddAssessment(course);
                        case 2 -> course = DataModify.ModifyData(course);
                        case 3 -> course = DataModify.EditWeights(course);
                        case 4 -> DataProcessing.ShowGrades(course);
                        case 5 -> DataProcessing.SortGrades(course);
                        case 6 -> DataProcessing.DataSearch(course);
                        case 7 -> DataModify.SaveCourse(course);
                        case 8 -> course = DataModify.LoadCourse();
                        case 9 -> course = DataModify.ChangeTarget(course);
                        case 10 -> {
                            System.out.println("Goodbye.");
                            return;
                        }
                    }
                } catch (IllegalArgumentException | IOException e) {
                    System.out.println("Operation cancelled safely: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. No further changes were made.");
        } catch (IllegalArgumentException e) {
            System.out.println("Cannot start calculator: " + e.getMessage());
        }
    }
}
