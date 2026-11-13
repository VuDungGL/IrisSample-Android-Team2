package com.iritech.irissample;

import com.iritech.irissample.database.StudentEntity;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads the header used by sample_students_import.csv; only id and name are required. */
final class StudentCsvParser {
    static final class Result {
        final List<StudentEntity> students = new ArrayList<>();
        int skipped;
        final List<String> errors = new ArrayList<>();
        final List<Integer> lineNumbers = new ArrayList<>();
    }

    static Result parse(BufferedReader reader) throws IOException {
        String header = reader.readLine();
        if (header == null) throw new IllegalArgumentException("File CSV rỗng");
        if (header.startsWith("\uFEFF")) header = header.substring(1);
        List<String> columns = fields(header);
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < columns.size(); i++) index.put(columns.get(i).trim().toLowerCase(java.util.Locale.ROOT), i);
        if (!index.containsKey("student_id") || !index.containsKey("full_name")) {
            throw new IllegalArgumentException("Thiếu cột student_id hoặc full_name");
        }

        Result result = new Result();
        String line;
        int lineNumber = 1;
        // shortcut: quoted newlines are not supported, use a streaming CSV reader if sample schema needs them.
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.trim().isEmpty()) continue;
            try {
                List<String> row = fields(line);
                if (row.size() != columns.size()) throw new IllegalArgumentException("Sai số cột");
                String id = value(row, index, "student_id");
                String name = value(row, index, "full_name");
                if (id.isEmpty() || name.isEmpty()) throw new IllegalArgumentException("Thiếu mã hoặc tên");
                StudentValidation.requireValid(id, name, value(row, index, "email"), value(row, index, "phone"));
                String photo = value(row, index, "photo_path");
                result.students.add(new StudentEntity(id, name, value(row, index, "email"),
                        value(row, index, "phone"), photo.isEmpty() || "NULL".equalsIgnoreCase(photo) ? null : photo,
                        value(row, index, "checkin_password"), null));
                result.lineNumbers.add(lineNumber);
            } catch (IllegalArgumentException invalidRow) {
                result.skipped++;
                result.errors.add("Dòng " + lineNumber + ": " + invalidRow.getMessage());
            }
        }
        return result;
    }

    private static String value(List<String> row, Map<String, Integer> index, String name) {
        Integer column = index.get(name);
        return column == null ? "" : row.get(column).trim();
    }

    private static List<String> fields(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean closed = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { field.append('"'); i++; }
                else if (c == '"') { quoted = false; closed = true; }
                else field.append(c);
            } else if (c == '"' && field.toString().trim().isEmpty() && !closed) { field.setLength(0); quoted = true; }
            else if (c == '"') throw new IllegalArgumentException("CSV sai định dạng");
            else if (c == ',') { result.add(field.toString()); field.setLength(0); closed = false; }
            else if (closed && !Character.isWhitespace(c)) throw new IllegalArgumentException("CSV sai định dạng");
            else if (!closed) field.append(c);
        }
        if (quoted) throw new IllegalArgumentException("CSV thiếu dấu ngoặc kép");
        result.add(field.toString());
        return result;
    }
}
