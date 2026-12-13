package com.example.expense;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/** RAG: chunk -> embed -> store in pgvector -> retrieve top-k by cosine distance. */
@Service
public class RagService {

    private static final int CHUNK_WORDS = 200;
    private static final int OVERLAP_WORDS = 40;

    private final JdbcTemplate jdbc;
    private final LlmClient llm;

    public RagService(JdbcTemplate jdbc, LlmClient llm) { this.jdbc = jdbc; this.llm = llm; }

    public int ingest(int userId, String title, String text) throws Exception {
        Integer docId = jdbc.queryForObject(
                "INSERT INTO documents(user_id, title) VALUES (?,?) RETURNING id", Integer.class, userId, title);
        List<String> chunks = chunk(text);
        for (String c : chunks) {
            jdbc.update("INSERT INTO document_chunks(document_id, chunk_text, embedding) VALUES (?,?,?::vector)",
                    docId, c, toVectorLiteral(llm.embed(c)));
        }
        return chunks.size();
    }

    /** Top-k chunks for this user only (filter by user_id = privacy boundary). */
    public List<Map<String, Object>> search(int userId, String question, int k) throws Exception {
        String q = toVectorLiteral(llm.embed(question));
        return jdbc.queryForList("""
            SELECT d.title, c.chunk_text
            FROM document_chunks c JOIN documents d ON d.id = c.document_id
            WHERE d.user_id = ?
            ORDER BY c.embedding <=> ?::vector
            LIMIT ?
            """, userId, q, k);
    }

    /** Sliding window over words so context at chunk edges is not lost. */
    static List<String> chunk(String text) {
        String[] words = text.trim().split("\\s+");
        List<String> out = new ArrayList<>();
        int step = CHUNK_WORDS - OVERLAP_WORDS;
        for (int i = 0; i < words.length; i += step) {
            int end = Math.min(words.length, i + CHUNK_WORDS);
            out.add(String.join(" ", java.util.Arrays.copyOfRange(words, i, end)));
            if (end == words.length) break;
        }
        return out;
    }

    private static String toVectorLiteral(float[] v) {
        StringJoiner sj = new StringJoiner(",", "[", "]");
        for (float f : v) sj.add(Float.toString(f));
        return sj.toString();
    }
}
