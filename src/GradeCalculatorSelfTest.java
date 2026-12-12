import java.math.BigDecimal;
import java.util.List;

public class GradeCalculatorSelfTest {
    public static void main(String[] args) {
        Course course = new Course("ICS3U", n("80"), List.of(
                item("Quiz 1", Assessment.Category.QUIZ, "10", "80"),
                item("Assignment 1", Assessment.Category.ASSIGNMENT, "20", "90"),
                item("Project 1", Assessment.Category.PROJECT, "20", null),
                item("Test 1", Assessment.Category.TEST, "20", "70"),
                item("Final Exam", Assessment.Category.FINAL_EXAM, "30", null)));
        Course.Result result = course.calculate();
        equal(n("80.00"), result.currentGrade(), "per-item weighted grade");
        equal(n("80.00"), result.requiredRemainingAverage(), "target prediction");
        equal(n("90.00"), result.maximumPossible(), "maximum final grade");
        check(result.level().equals("4"), "OSSD level");

        Course zero = new Course("Zero", n("50"), List.of(
                item("Project", Assessment.Category.PROJECT, "50", "0"),
                item("Final", Assessment.Category.FINAL_EXAM, "50", null)));
        equal(n("0.00"), zero.calculate().currentGrade(), "real zero is completed");
        equal(n("50.00"), zero.calculate().remainingWeight(), "blank is upcoming");

        Course impossible = new Course("Impossible", n("95"), List.of(
                item("Quiz", Assessment.Category.QUIZ, "60", "50"),
                item("Final", Assessment.Category.FINAL_EXAM, "40", null)));
        check(impossible.calculate().targetStatus() == Course.TargetStatus.NOT_POSSIBLE, "impossible target");

        expectInvalid(() -> new Course("Bad", n("80"), List.of(
                item("Quiz", Assessment.Category.QUIZ, "99", "80"))), "weight total");
        expectInvalid(() -> item("Quiz", Assessment.Category.QUIZ, "0", "80"), "zero weight");
        expectInvalid(() -> item("Quiz", Assessment.Category.QUIZ, "100", "100.01"), "score range");
        expectInvalid(() -> new Course("No scores", n("80"), List.of(
                item("Quiz", Assessment.Category.QUIZ, "100", null))), "completed score required");

        System.out.println("All GPA calculator self-tests passed.");
    }

    private static Assessment item(String name, Assessment.Category category, String weight, String score) {
        return new Assessment(name, category, n(weight), score == null ? null : n(score));
    }

    private static BigDecimal n(String value) {
        return new BigDecimal(value);
    }

    private static void equal(BigDecimal expected, BigDecimal actual, String label) {
        if (expected.compareTo(actual) != 0) throw new AssertionError(label + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static void expectInvalid(Runnable action, String label) {
        try {
            action.run();
            throw new AssertionError(label + ": invalid input was accepted");
        } catch (IllegalArgumentException expected) {
            // Expected validation failure.
        }
    }
}
