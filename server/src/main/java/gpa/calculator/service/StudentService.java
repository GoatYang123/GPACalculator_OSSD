package gpa.calculator.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class StudentService {
    private static final String UNKNOWN_USER_CREDENTIAL =
            "PBKDF2WithHmacSHA256$210000$AAECAwQFBgcICQoLDA0ODw==$qadn21VBfPAPL7rXaWCV/ptB9WgclCOF64EwwqHWDg0=";

    private final Path studentsFile;
    private volatile Map<String, StudentCredential> studentsByName = Map.of();
    private long lastModified = Long.MIN_VALUE;

    public StudentService(@Value("${gpa.students-file}") Path studentsFile) throws IOException {
        this.studentsFile = studentsFile.toAbsolutePath().normalize();
        reload();
    }

    public synchronized void reload() throws IOException {
        if (!Files.isRegularFile(studentsFile)) {
            throw new IOException("Student credential file not found / 找不到学生凭据文件：" + studentsFile);
        }
        List<String> lines = Files.readAllLines(studentsFile, StandardCharsets.UTF_8);
        Map<String, StudentCredential> loaded = new LinkedHashMap<>();
        int lineNumber = 0;
        for (String rawLine : lines) {
            lineNumber++;
            String line = rawLine.strip().replace("\uFEFF", "");
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int separator = line.indexOf('|');
            if (separator <= 0 || separator == line.length() - 1) {
                throw invalidLine(lineNumber);
            }
            String name = line.substring(0, separator).strip();
            String credential = line.substring(separator + 1).strip();
            validateName(name, lineNumber);
            if (!PasswordHasher.isValidCredential(credential)) {
                throw invalidLine(lineNumber);
            }
            String normalized = NameNormalizer.normalize(name);
            StudentCredential previous = loaded.putIfAbsent(normalized, new StudentCredential(name, credential));
            if (previous != null) {
                throw new IOException("Duplicate normalized name on line " + lineNumber
                        + " / 学生名单第 " + lineNumber + " 行规范化后重复");
            }
        }
        if (loaded.isEmpty()) {
            throw new IOException("Student credential file is empty / 学生凭据文件为空，请每行填写“姓名|密码哈希”");
        }
        studentsByName = Collections.unmodifiableMap(loaded);
        lastModified = Files.getLastModifiedTime(studentsFile).toMillis();
    }

    public Optional<String> authenticate(String rawName, String rawPassword) {
        reloadWhenChanged();
        StudentCredential student = studentsByName.get(NameNormalizer.normalize(rawName));
        String credential = student == null ? UNKNOWN_USER_CREDENTIAL : student.passwordHash();
        boolean passwordMatches = PasswordHasher.matches(rawPassword, credential);
        if (student == null || !passwordMatches) {
            return Optional.empty();
        }
        return Optional.of(student.name());
    }

    private static IOException invalidLine(int lineNumber) {
        return new IOException("Invalid credential on line " + lineNumber
                + " / 第 " + lineNumber + " 行格式无效，应为“姓名|PBKDF2 密码哈希”，不得保存明文密码");
    }

    private static void validateName(String name, int lineNumber) throws IOException {
        if (name.isBlank() || name.contains("|") || name.contains("\r") || name.contains("\n")
                || name.codePointCount(0, name.length()) > 80) {
            throw new IOException("Invalid student name on line " + lineNumber
                    + " / 学生名单第 " + lineNumber + " 行姓名无效");
        }
    }

    private void reloadWhenChanged() {
        try {
            long currentModified = Files.getLastModifiedTime(studentsFile).toMillis();
            if (currentModified != lastModified) {
                synchronized (this) {
                    if (Files.getLastModifiedTime(studentsFile).toMillis() != lastModified) {
                        reload();
                    }
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not read student credentials / 学生凭据读取失败，请检查文件和编码", ex);
        }
    }

    private record StudentCredential(String name, String passwordHash) {
    }
}
