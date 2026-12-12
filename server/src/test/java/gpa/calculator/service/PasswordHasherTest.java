package gpa.calculator.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordHasherTest {
    private static final String TEST_PASSWORD = "HasherTest!2026";

    @Test
    void correctPasswordMatchesAndWrongPasswordFails() {
        String credential = PasswordHasher.hashPassword(TEST_PASSWORD.toCharArray());
        assertThat(PasswordHasher.matches(TEST_PASSWORD, credential)).isTrue();
        assertThat(PasswordHasher.matches("WrongPassword!2026", credential)).isFalse();
        assertThat(credential).doesNotContain(TEST_PASSWORD);
    }

    @Test
    void samePasswordGetsDifferentSaltAndHash() {
        String first = PasswordHasher.hashPassword(TEST_PASSWORD.toCharArray());
        String second = PasswordHasher.hashPassword(TEST_PASSWORD.toCharArray());
        assertThat(first).isNotEqualTo(second);
        assertThat(first.split("\\$")[2]).isNotEqualTo(second.split("\\$")[2]);
        assertThat(PasswordHasher.matches(TEST_PASSWORD, first)).isTrue();
        assertThat(PasswordHasher.matches(TEST_PASSWORD, second)).isTrue();
    }

    @Test
    void malformedAndTamperedCredentialsAreRejected() {
        String credential = PasswordHasher.hashPassword(TEST_PASSWORD.toCharArray());
        String tampered = credential.substring(0, credential.length() - 2) + "AA";
        assertThat(PasswordHasher.matches(TEST_PASSWORD, tampered)).isFalse();
        assertThat(PasswordHasher.matches(TEST_PASSWORD, TEST_PASSWORD)).isFalse();
        assertThat(PasswordHasher.matches(TEST_PASSWORD, null)).isFalse();
        assertThat(PasswordHasher.matches(null, credential)).isFalse();
        assertThat(PasswordHasher.isValidCredential("PBKDF2WithHmacSHA256$1$bad$bad")).isFalse();
    }

    @Test
    void rosterContainsOnlyHashedCredentialsAndNoTestPassword() throws IOException {
        String roster = Files.readString(Path.of("src/test/resources/students.txt"));
        assertThat(roster).doesNotContain("GpaTest!2026");
        assertThat(roster.lines()
                .map(String::strip)
                .filter(line -> !line.isEmpty() && !line.startsWith("#")))
                .allSatisfy(line -> {
                    assertThat(line).contains("|PBKDF2WithHmacSHA256$");
                    assertThat(PasswordHasher.isValidCredential(line.substring(line.indexOf('|') + 1))).isTrue();
                });
    }
}
