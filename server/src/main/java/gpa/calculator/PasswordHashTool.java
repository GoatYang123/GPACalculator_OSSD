package gpa.calculator;

import gpa.calculator.service.PasswordHasher;

import java.io.Console;
import java.util.Arrays;

/** Interactive credential generator; passwords are never accepted as command-line arguments. */
public final class PasswordHashTool {
    private PasswordHashTool() {
    }

    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("Run this tool in an interactive terminal / 请在交互式终端中运行此工具");
            return;
        }
        String name = console.readLine("Student name / 学生姓名: ").strip();
        if (name.isEmpty() || name.contains("|") || name.contains("\r") || name.contains("\n")
                || name.codePointCount(0, name.length()) > 80) {
            System.err.println("Invalid student name / 学生姓名无效");
            return;
        }
        char[] password = console.readPassword("Password (8–200 characters) / 密码: ");
        char[] confirmation = console.readPassword("Confirm password / 再次输入密码: ");
        try {
            if (password == null || confirmation == null || !Arrays.equals(password, confirmation)) {
                System.err.println("Passwords do not match / 两次输入的密码不一致");
                return;
            }
            String credential = PasswordHasher.hashPassword(password);
            console.printf("Add this line to students.txt / 将以下整行加入 students.txt:%n%s|%s%n", name, credential);
        } catch (IllegalArgumentException ex) {
            System.err.println(ex.getMessage());
        } finally {
            if (password != null) Arrays.fill(password, '\0');
            if (confirmation != null) Arrays.fill(confirmation, '\0');
        }
    }
}
