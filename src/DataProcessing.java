import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class DataProcessing {
    static final Scanner sc = new Scanner(System.in);

    public static String readLine(String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) {
            throw new NoSuchElementException("Input closed.");
        }
        return sc.nextLine().strip();
    }

    public static int readInt(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) return number;
            } catch (NumberFormatException ignored) {
                // A single message below covers both invalid format and invalid range.
            }
            System.out.println("Enter a whole number from " + min + " to " + max + ".");
        }
    }

    public static BigDecimal readDecimal(String prompt, boolean allowBlank, boolean allowZero) {
        while (true) {
            String raw = readLine(prompt);
            if (raw.isEmpty() && allowBlank) return null;
            try {
                if (!raw.matches("\\d+(\\.\\d{1,2})?")) throw new NumberFormatException();
                BigDecimal value = new BigDecimal(raw);
                if ((allowZero ? value.compareTo(BigDecimal.ZERO) >= 0 : value.compareTo(BigDecimal.ZERO) > 0)
                        && value.compareTo(new BigDecimal("100")) <= 0) return value;
            } catch (NumberFormatException ignored) {
                // A single message below covers both invalid format and invalid range.
            }
            System.out.println("Enter " + (allowZero ? "0-100" : "a number greater than 0 and at most 100")
                    + ", with at most 2 decimal places" + (allowBlank ? ", or leave blank." : "."));
        }
    }

    public static void showResult(Course course) {
        Course.Result result = course.calculate();
        System.out.println("\n==================================================");
        System.out.println(course.subject() + " | Current weighted grade: " + result.currentGrade()
                + "% | Level " + result.level());
        System.out.println("Completed weight: " + result.completedWeight() + "% | Planned weight: "
                + result.plannedWeight() + "% | Not yet planned: " + result.unassignedWeight() + "%");
        System.out.println("All remaining course weight: " + result.remainingWeight() + "% | Assessments: "
                + result.completedCount() + "/" + course.assessments().size());
        System.out.println("Target: " + course.target() + "% | " + result.targetDescription());
        System.out.println("Maximum possible final grade: " + result.maximumPossible() + "%");
        System.out.println("==================================================");
    }

    public static void ShowGrades(Course course) {
        System.out.println("\nAll assessments (blank scores are upcoming, not zero):");
        for (int i = 0; i < course.assessments().size(); i++) {
            Assessment item = course.assessments().get(i);
            System.out.printf("%2d. %-28s %-12s weight=%6s%% score=%s%%%n", i + 1, item.name(),
                    item.category().displayName(), item.weight().stripTrailingZeros().toPlainString(),
                    item.score() == null ? "Upcoming" : item.score().stripTrailingZeros().toPlainString());
        }
    }

    public static void SortGrades(Course course) {
        List<Assessment> sorted = new ArrayList<>(course.assessments());
        sorted.removeIf(item -> item.score() == null);
        sorted.sort(Comparator.comparing(Assessment::score));
        System.out.println("\nCompleted grades from lowest to highest:");
        sorted.forEach(item -> System.out.println(item.name() + ": " + item.score() + "% ("
                + item.category().displayName() + ")"));
    }

    public static void DataSearch(Course course) {
        System.out.println("1. Search by name\n2. Search by exact score\n3. Search by OSSD level");
        int option = readInt("Choose: ", 1, 3);
        List<Assessment> matches = new ArrayList<>();
        if (option == 1) {
            String query = readLine("Name contains: ").toLowerCase();
            course.assessments().stream().filter(item -> item.name().toLowerCase().contains(query)).forEach(matches::add);
        } else if (option == 2) {
            BigDecimal score = readDecimal("Exact score: ", false, true);
            course.assessments().stream().filter(item -> item.score() != null && item.score().compareTo(score) == 0).forEach(matches::add);
        } else {
            String level = readLine("Level (4/3/2/1/R): ").toUpperCase();
            course.assessments().stream().filter(item -> item.score() != null && Course.level(item.score()).equals(level)).forEach(matches::add);
        }
        if (matches.isEmpty()) System.out.println("No matching assessments.");
        else matches.forEach(item -> System.out.println(item.name() + " | " + item.category().displayName() + " | "
                + item.score() + "% | weight " + item.weight() + "%"));
    }
}
