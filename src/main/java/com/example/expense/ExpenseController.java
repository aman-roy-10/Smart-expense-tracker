package com.example.expense;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Expense CRUD and SQL analytics. userId comes from the X-User-Id header (see README: add JWT next). */
@RestController
@RequestMapping("/api")
public class ExpenseController {

    public record ExpenseRequest(int categoryId, BigDecimal amount, LocalDate spentOn, String description) {}

    private final JdbcTemplate jdbc;

    public ExpenseController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/expenses")
    public List<Map<String, Object>> list(@RequestHeader(value = "X-User-Id", defaultValue = "1") int userId) {
        return jdbc.queryForList("""
            SELECT e.id, e.amount, e.spent_on, e.description, c.name AS category
            FROM expenses e JOIN categories c ON c.id = e.category_id
            WHERE e.user_id = ?
            ORDER BY e.spent_on DESC, e.id DESC
            """, userId);
    }

    @PostMapping("/expenses")
    public ResponseEntity<?> add(@RequestHeader(value = "X-User-Id", defaultValue = "1") int userId,
                                 @RequestBody ExpenseRequest r) {
        if (r.amount() == null || r.amount().signum() <= 0 || r.spentOn() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Amount must be positive and date is required."));
        }
        jdbc.update("INSERT INTO expenses(user_id, category_id, amount, spent_on, description) VALUES (?,?,?,?,?)",
                userId, r.categoryId(), r.amount(), r.spentOn(), r.description());
        return ResponseEntity.ok(Map.of("status", "added"));
    }

    @DeleteMapping("/expenses/{id}")
    public ResponseEntity<?> delete(@RequestHeader(value = "X-User-Id", defaultValue = "1") int userId,
                                    @PathVariable int id) {
        int n = jdbc.update("DELETE FROM expenses WHERE id = ? AND user_id = ?", id, userId);
        return n == 0 ? ResponseEntity.notFound().build() : ResponseEntity.ok(Map.of("status", "deleted"));
    }

    @GetMapping("/categories")
    public List<Map<String, Object>> categories() {
        return jdbc.queryForList("SELECT id, name FROM categories ORDER BY name");
    }

    /** Monthly totals with a window function for the running total. */
    @GetMapping("/analytics/monthly")
    public List<Map<String, Object>> monthly(@RequestHeader(value = "X-User-Id", defaultValue = "1") int userId) {
        return jdbc.queryForList("""
            SELECT month, total, SUM(total) OVER (ORDER BY month) AS running_total
            FROM (
              SELECT TO_CHAR(spent_on, 'YYYY-MM') AS month, SUM(amount) AS total
              FROM expenses WHERE user_id = ?
              GROUP BY TO_CHAR(spent_on, 'YYYY-MM')
            ) m
            ORDER BY month
            """, userId);
    }

    @GetMapping("/analytics/categories")
    public List<Map<String, Object>> byCategory(@RequestHeader(value = "X-User-Id", defaultValue = "1") int userId) {
        return jdbc.queryForList("""
            SELECT c.name AS category, SUM(e.amount) AS total, COUNT(*) AS count
            FROM expenses e JOIN categories c ON c.id = e.category_id
            WHERE e.user_id = ?
            GROUP BY c.name
            HAVING SUM(e.amount) > 0
            ORDER BY total DESC
            """, userId);
    }
}
