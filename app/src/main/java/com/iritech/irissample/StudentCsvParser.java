
package com.iritech.irissample;

import com.iritech.irissample.database.StudentEntity;
import com.iritech.irissample.database.face.FaceSimilarityCalculator;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class StudentCsvParser {

    static final class Result {
        final List<StudentEntity> students = new ArrayList<>();
        int skipped;
    }

    static Result parse(BufferedReader reader) throws IOException {
        String header = reader.readLine();

        if (header == null) {
            throw new IllegalArgumentException("File CSV rỗng");
        }

        if (header.startsWith("\uFEFF")) {
            header = header.substring(1);
        }

        List<String> columns = fields(header);
        Map<String, Integer> index = new HashMap<>();

        for (int i = 0; i < columns.size(); i++) {
            index.put(columns.get(i).trim().toLowerCase(
                    java.util.Locale.ROOT), i);
        }

        if (!index.containsKey("student_id")
                || !index.containsKey("full_name")) {
            throw new IllegalArgumentException(
                    "Thiếu cột student_id hoặc full_name");
        }

        Result result = new Result();
        String line;

        while ((line = reader.readLine()) != null) {
            if (line.trim().isEmpty()) continue;

            try {
                List<String> row = fields(line);

                if (row.size() != columns.size()) {
                    throw new IllegalArgumentException("Sai số cột");
                }

                String id = value(row, index, "student_id");
                String name = value(row, index, "full_name");

                if (id.isEmpty() || name.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Thiếu mã hoặc tên");
                }

                String photo = value(row, index, "photo_path");
                String rawEmbedding = value(
                        row, index, "embedding_192");

                float[] embedding = null;

                // Nếu CSV có embedding thì chuyển JSON thành float[192].
                if (!rawEmbedding.isEmpty()) {
                    embedding = parseEmbedding(rawEmbedding);
                }

                result.students.add(new StudentEntity(
                        id,
                        name,
                        value(row, index, "email"),
                        value(row, index, "phone"),
                        photo.isEmpty()
                                || "NULL".equalsIgnoreCase(photo)
                                ? null : photo,
                        value(row, index, "checkin_password"),
                        embedding
                ));

            } catch (IllegalArgumentException invalidRow) {
                result.skipped++;
            }
        }

        return result;
    }

    private static float[] parseEmbedding(String json) {
        try {
            JSONArray array = new JSONArray(json);

            if (array.length()
                    != FaceSimilarityCalculator.VECTOR_DIMENSION) {
                throw new IllegalArgumentException(
                        "Embedding phải có đúng 192 chiều");
            }

            float[] vector = new float[array.length()];

            for (int i = 0; i < array.length(); i++) {
                double value = array.getDouble(i);

                if (Double.isNaN(value)
                        || Double.isInfinite(value)
                        || value > Float.MAX_VALUE
                        || value < -Float.MAX_VALUE) {
                    throw new IllegalArgumentException(
                            "Embedding chứa giá trị không hợp lệ");
                }

                vector[i] = (float) value;
            }

            if (!FaceSimilarityCalculator.isValidEmbedding(vector)) {
                throw new IllegalArgumentException(
                        "Embedding không hợp lệ");
            }

            return vector;

        } catch (JSONException e) {
            throw new IllegalArgumentException(
                    "Không đọc được embedding JSON", e);
        }
    }

    private static String value(
            List<String> row,
            Map<String, Integer> index,
            String name) {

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
                if (c == '"' && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                    closed = true;
                } else {
                    field.append(c);
                }

            } else if (c == '"' && field.length() == 0 && !closed) {
                quoted = true;

            } else if (c == '"') {
                throw new IllegalArgumentException(
                        "CSV sai định dạng");

            } else if (c == ',') {
                result.add(field.toString());
                field.setLength(0);
                closed = false;

            } else if (closed && !Character.isWhitespace(c)) {
                throw new IllegalArgumentException(
                        "CSV sai định dạng");

            } else if (!closed) {
                field.append(c);
            }
        }

        if (quoted) {
            throw new IllegalArgumentException(
                    "CSV thiếu dấu ngoặc kép");
        }

        result.add(field.toString());
        return result;
    }
}
