import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public record Course(String subject, BigDecimal target, List<Assessment> assessments) {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final MathContext CONTEXT = new MathContext(16, RoundingMode.HALF_UP);

    public Course {
        subject = subject == null ? "" : subject.strip();
        if (subject.isEmpty() || subject.length() > 80) {
            throw new IllegalArgumentException("Subject is required (maximum 80 characters).");
        }
        if (target == null || target.compareTo(BigDecimal.ZERO) < 0 || target.compareTo(HUNDRED) > 0
                || target.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Target must be between 0 and 100, with no more than 2 decimal places.");
        }
        if (assessments == null || assessments.isEmpty() || assessments.size() > 100) {
            throw new IllegalArgumentException("Enter between 1 and 100 assessments.");
        }
        assessments = List.copyOf(assessments);
        BigDecimal totalWeight = BigDecimal.ZERO;
        Set<String> names = new HashSet<>();
        int finalExams = 0;
        int completed = 0;
        for (Assessment item : assessments) {
            if (item == null || !names.add(item.name().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Assessment names must be unique and cannot be empty.");
            }
            if (item.category() == Assessment.Category.FINAL_EXAM && ++finalExams > 1) {
                throw new IllegalArgumentException("Only one Final Exam is allowed.");
            }
            totalWeight = totalWeight.add(item.weight());
            if (item.score() != null) completed++;
        }
        if (totalWeight.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("Total weight cannot exceed 100%; current total is "
                    + totalWeight.stripTrailingZeros().toPlainString() + "%.");
        }
        if (completed == 0) {
            throw new IllegalArgumentException("Enter at least one completed score; leave upcoming scores blank.");
        }
    }

    public Course withAssessments(List<Assessment> newAssessments) {
        return new Course(subject, target, newAssessments);
    }

    public Course withTarget(BigDecimal newTarget) {
        return new Course(subject, newTarget, assessments);
    }

    public Result calculate() {
        BigDecimal earned = BigDecimal.ZERO;
        BigDecimal completedWeight = BigDecimal.ZERO;
        BigDecimal plannedWeight = BigDecimal.ZERO;
        int completed = 0;
        for (Assessment item : assessments) {
            plannedWeight = plannedWeight.add(item.weight());
            if (item.score() != null) {
                earned = earned.add(item.score().multiply(item.weight()));
                completedWeight = completedWeight.add(item.weight());
                completed++;
            }
        }
        BigDecimal remainingWeight = HUNDRED.subtract(completedWeight);
        BigDecimal unassignedWeight = HUNDRED.subtract(plannedWeight);
        BigDecimal current = earned.divide(completedWeight, CONTEXT);
        BigDecimal maximum = earned.add(remainingWeight.multiply(HUNDRED)).divide(HUNDRED, CONTEXT);
        BigDecimal required = null;
        TargetStatus status;
        if (remainingWeight.compareTo(BigDecimal.ZERO) == 0) {
            status = earned.divide(HUNDRED, CONTEXT).compareTo(target) >= 0
                    ? TargetStatus.ALREADY_REACHED : TargetStatus.NOT_POSSIBLE;
        } else {
            required = target.multiply(HUNDRED).subtract(earned).divide(remainingWeight, CONTEXT);
            if (required.compareTo(BigDecimal.ZERO) <= 0) status = TargetStatus.ALREADY_REACHED;
            else if (required.compareTo(HUNDRED) > 0) status = TargetStatus.NOT_POSSIBLE;
            else status = TargetStatus.ON_TRACK;
        }
        return new Result(round(current), level(current), round(completedWeight), round(plannedWeight),
                round(unassignedWeight), round(remainingWeight), round(maximum),
                required == null ? null : round(required), status, completed);
    }

    public static String level(BigDecimal grade) {
        if (grade.compareTo(new BigDecimal("80")) >= 0) return "4";
        if (grade.compareTo(new BigDecimal("70")) >= 0) return "3";
        if (grade.compareTo(new BigDecimal("60")) >= 0) return "2";
        if (grade.compareTo(new BigDecimal("50")) >= 0) return "1";
        return "R";
    }

    private static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public enum TargetStatus { ON_TRACK, ALREADY_REACHED, NOT_POSSIBLE }

    public record Result(BigDecimal currentGrade, String level, BigDecimal completedWeight,
                         BigDecimal plannedWeight, BigDecimal unassignedWeight,
                         BigDecimal remainingWeight, BigDecimal maximumPossible,
                         BigDecimal requiredRemainingAverage, TargetStatus targetStatus, int completedCount) {
        public String targetDescription() {
            return switch (targetStatus) {
                case ON_TRACK -> "You need a weighted average of " + requiredRemainingAverage
                        + "% on the remaining " + remainingWeight + "% of the course.";
                case ALREADY_REACHED -> "Your target is secured, even with 0 on all remaining work.";
                case NOT_POSSIBLE -> remainingWeight.compareTo(BigDecimal.ZERO) == 0
                        ? "The course is complete and the final grade is below your target."
                        : "Target impossible: even 100 on all remaining work gives at most " + maximumPossible + "%.";
            };
        }
    }
}
