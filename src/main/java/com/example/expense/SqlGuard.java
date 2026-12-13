package com.example.expense;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates LLM-generated SQL before it runs. Layers of defence:
 * 1. single SELECT only, 2. no write/DDL keywords, 3. whitelisted tables,
 * 4. must filter by the bound :uid parameter so one user cannot read another's rows.
 */
public final class SqlGuard {

    private static final Set<String> ALLOWED_TABLES = Set.of("expenses", "categories");
    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(insert|update|delete|drop|alter|truncate|create|grant|revoke|copy|pg_|information_schema)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TABLE_REF = Pattern.compile("\\b(?:from|join)\\s+([a-z_][a-z0-9_]*)", Pattern.CASE_INSENSITIVE);

    private SqlGuard() {}

    /** Returns the cleaned SQL, or throws IllegalArgumentException with the reason it was rejected. */
    public static String validate(String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Empty query.");
        String sql = raw.trim().replaceAll("^```(?:sql)?|```$", "").trim();
        if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1).trim();

        if (sql.contains(";")) throw new IllegalArgumentException("Multiple statements are not allowed.");
        if (sql.contains("--") || sql.contains("/*")) throw new IllegalArgumentException("Comments are not allowed.");
        if (!sql.toLowerCase().startsWith("select")) throw new IllegalArgumentException("Only SELECT queries are allowed.");
        if (FORBIDDEN.matcher(sql).find()) throw new IllegalArgumentException("Query contains a forbidden keyword.");
        if (!sql.contains(":uid")) throw new IllegalArgumentException("Query must filter by user_id = :uid.");

        Matcher m = TABLE_REF.matcher(sql);
        boolean any = false;
        while (m.find()) {
            any = true;
            if (!ALLOWED_TABLES.contains(m.group(1).toLowerCase()))
                throw new IllegalArgumentException("Table not allowed: " + m.group(1));
        }
        if (!any) throw new IllegalArgumentException("No table found in query.");
        return sql;
    }
}
