import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class DataModify {
    private static final Path SAVE_FILE = Path.of("course-grades.tsv");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public static Course BasicInforInput() {
        String subject;
        do {
            subject = DataProcessing.readLine("Subject name: ");
        } while (subject.isEmpty() || subject.length() > 80);
        BigDecimal target = DataProcessing.readDecimal("Target grade (0-100): ", false, true);
        List<Assessment> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        System.out.println("\nEnter the assessments you know so far; you do not need to plan the whole course.");
        System.out.println("Each item needs its own weight. Total weight cannot exceed 100%.");
        System.out.println("Leave a score blank if it is upcoming; enter a real 0 as 0.");
        while (total.compareTo(HUNDRED) < 0) {
            if (!items.isEmpty() && !readYesNo("Add another assessment? (Y/n): ")) break;
            BigDecimal remaining = HUNDRED.subtract(total);
            System.out.println("\nAssessment " + (items.size() + 1) + " | Unplanned weight: " + remaining + "%");
            String name;
            do {
                name = DataProcessing.readLine("Assessment name: ");
            } while (name.isEmpty() || name.length() > 80);
            Assessment.Category category = chooseCategory();
            BigDecimal weight = DataProcessing.readDecimal("Weight % (remaining " + remaining + "): ", false, false);
            if (weight.compareTo(remaining) > 0) {
                System.out.println("This weight exceeds the remaining " + remaining + "%. Please enter this item again.");
                continue;
            }
            BigDecimal score = DataProcessing.readDecimal("Score % (blank if upcoming): ", true, true);
            try {
                items.add(new Assessment(name, category, weight, score));
                total = total.add(weight);
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid assessment: " + e.getMessage());
            }
            if (items.size() >= 100 && total.compareTo(HUNDRED) < 0) break;
        }

        while (true) {
            try {
                return new Course(subject, target, items);
            } catch (IllegalArgumentException e) {
                if (!e.getMessage().startsWith("Enter at least one completed")) throw e;
                System.out.println(e.getMessage());
                int choice = chooseAssessment(items);
                BigDecimal score = DataProcessing.readDecimal("Completed score: ", false, true);
                items.set(choice, items.get(choice).withScore(score));
            }
        }
    }

    private static boolean readYesNo(String prompt) {
        while (true) {
            String answer = DataProcessing.readLine(prompt).toLowerCase();
            if (answer.isEmpty() || answer.equals("y") || answer.equals("yes")) return true;
            if (answer.equals("n") || answer.equals("no")) return false;
            System.out.println("Enter Y for yes or N for no.");
        }
    }

    private static Assessment.Category chooseCategory() {
        Assessment.Category[] categories = Assessment.Category.values();
        System.out.println("Category:");
        for (int i = 0; i < categories.length; i++) {
            System.out.println((i + 1) + ". " + categories[i].displayName());
        }
        return categories[DataProcessing.readInt("Choose category: ", 1, categories.length) - 1];
    }

    public static Course AddAssessment(Course course) {
        BigDecimal planned = course.assessments().stream().map(Assessment::weight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remaining = HUNDRED.subtract(planned);
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            System.out.println("The course already has 100% planned weight; edit an existing weight instead.");
            return course;
        }
        if (course.assessments().size() >= 100) {
            System.out.println("Maximum 100 assessments reached.");
            return course;
        }
        String name;
        do {
            name = DataProcessing.readLine("Assessment name: ");
        } while (name.isEmpty() || name.length() > 80);
        Assessment.Category category = chooseCategory();
        BigDecimal weight = DataProcessing.readDecimal("Weight % (unplanned " + remaining + "): ", false, false);
        if (weight.compareTo(remaining) > 0) {
            throw new IllegalArgumentException("This weight exceeds the unplanned " + remaining + "%.");
        }
        BigDecimal score = DataProcessing.readDecimal("Score % (blank if upcoming): ", true, true);
        List<Assessment> changed = new ArrayList<>(course.assessments());
        changed.add(new Assessment(name, category, weight, score));
        return course.withAssessments(changed);
    }

    public static Course ModifyData(Course course) {
        DataProcessing.ShowGrades(course);
        int choice = chooseAssessment(course.assessments());
        BigDecimal score = DataProcessing.readDecimal("New score % (blank if upcoming): ", true, true);
        List<Assessment> changed = new ArrayList<>(course.assessments());
        changed.set(choice, changed.get(choice).withScore(score));
        return course.withAssessments(changed);
    }

    public static Course EditWeights(Course course) {
        System.out.println("Enter every weight again. The new total cannot exceed 100%.");
        List<Assessment> changed = new ArrayList<>();
        for (Assessment item : course.assessments()) {
            BigDecimal weight = DataProcessing.readDecimal(item.name() + " weight %: ", false, false);
            changed.add(item.withWeight(weight));
        }
        return course.withAssessments(changed);
    }

    public static Course ChangeTarget(Course course) {
        return course.withTarget(DataProcessing.readDecimal("New target grade: ", false, true));
    }

    private static int chooseAssessment(List<Assessment> items) {
        return DataProcessing.readInt("Assessment number (1-" + items.size() + "): ", 1, items.size()) - 1;
    }

    public static void SaveCourse(Course course) throws IOException {
        List<String> lines = new ArrayList<>();
        Base64.Encoder encoder = Base64.getEncoder();
        lines.add("# OSSD GPA Calculator v2; UTF-8 TSV; Base64 text fields");
        lines.add("COURSE\t" + encode(course.subject()) + "\t" + course.target());
        for (Assessment item : course.assessments()) {
            lines.add("ITEM\t" + encode(item.name()) + "\t" + item.category().name() + "\t"
                    + item.weight() + "\t" + (item.score() == null ? "" : item.score()));
        }
        Path temporary = Path.of("course-grades.tmp");
        Files.write(temporary, lines, StandardCharsets.UTF_8);
        try {
            Files.move(temporary, SAVE_FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, SAVE_FILE, StandardCopyOption.REPLACE_EXISTING);
        }
        System.out.println("Saved to " + SAVE_FILE.toAbsolutePath());
    }

    public static Course LoadCourse() throws IOException {
        List<String> lines = Files.readAllLines(SAVE_FILE, StandardCharsets.UTF_8);
        if (lines.size() > 102) throw new IOException("Save file has too many rows.");
        String subject = null;
        BigDecimal target = null;
        List<Assessment> items = new ArrayList<>();
        try {
            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = line.split("\t", -1);
                if (fields[0].equals("COURSE") && fields.length == 3 && subject == null) {
                    subject = decode(fields[1]);
                    target = new BigDecimal(fields[2]);
                } else if (fields[0].equals("ITEM") && fields.length == 5) {
                    items.add(new Assessment(decode(fields[1]), Assessment.Category.valueOf(fields[2]),
                            new BigDecimal(fields[3]), fields[4].isEmpty() ? null : new BigDecimal(fields[4])));
                } else {
                    throw new IOException("Invalid save-file row.");
                }
            }
            Course loaded = new Course(subject, target, items);
            System.out.println("Loaded " + SAVE_FILE.toAbsolutePath());
            return loaded;
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IOException("Save file is invalid; current course was kept: " + e.getMessage(), e);
        }
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) throws IOException {
        try {
            return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid encoded text in save file.", e);
        }
    }
}
