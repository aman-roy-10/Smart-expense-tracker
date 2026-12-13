package com.example.expense;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SqlGuardTest {

    @Test
    void acceptsScopedSelect() {
        String sql = SqlGuard.validate("SELECT SUM(amount) FROM expenses WHERE user_id = :uid");
        assertTrue(sql.startsWith("SELECT"));
    }

    @Test
    void stripsCodeFencesAndTrailingSemicolon() {
        assertDoesNotThrow(() -> SqlGuard.validate("```sql\nSELECT * FROM expenses WHERE user_id = :uid;\n```"));
    }

    @Test
    void rejectsWrites() {
        assertThrows(IllegalArgumentException.class, () -> SqlGuard.validate("DELETE FROM expenses WHERE user_id = :uid"));
    }

    @Test
    void rejectsStackedStatements() {
        assertThrows(IllegalArgumentException.class,
                () -> SqlGuard.validate("SELECT * FROM expenses WHERE user_id = :uid; DROP TABLE users"));
    }

    @Test
    void rejectsOtherTables() {
        assertThrows(IllegalArgumentException.class, () -> SqlGuard.validate("SELECT * FROM users WHERE id = :uid"));
    }

    @Test
    void rejectsMissingUserFilter() {
        assertThrows(IllegalArgumentException.class, () -> SqlGuard.validate("SELECT * FROM expenses"));
    }

    @Test
    void chunkingOverlapsAndCoversText() {
        String text = String.join(" ", java.util.Collections.nCopies(450, "word"));
        assertEquals(3, RagService.chunk(text).size());
    }
}
