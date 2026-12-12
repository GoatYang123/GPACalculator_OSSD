import java.math.BigDecimal;

public record Assessment(String name, Category category, BigDecimal weight, BigDecimal score) {
    public Assessment {
        name = name == null ? "" : name.strip();
        if (name.isEmpty() || name.length() > 80) {
            throw new IllegalArgumentException("Assessment name is required (maximum 80 characters).");
        }
        if (category == null) {
            throw new IllegalArgumentException("Assessment category is required.");
        }
        validate(weight, false, "Weight");
        if (score != null) {
            validate(score, true, "Score");
        }
    }

    private static void validate(BigDecimal value, boolean allowZero, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0
                || (!allowZero && value.compareTo(BigDecimal.ZERO) == 0)
                || value.compareTo(new BigDecimal("100")) > 0
                || value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(label + " must be " + (allowZero ? "0-100" : "greater than 0 and at most 100")
                    + ", with no more than 2 decimal places.");
        }
    }

    public Assessment withScore(BigDecimal newScore) {
        return new Assessment(name, category, weight, newScore);
    }

    public Assessment withWeight(BigDecimal newWeight) {
        return new Assessment(name, category, newWeight, score);
    }

    public enum Category {
        QUIZ("Quiz"), ASSIGNMENT("Assignment"), PROJECT("Project"), TEST("Test"), FINAL_EXAM("Final Exam");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }
    }
}
