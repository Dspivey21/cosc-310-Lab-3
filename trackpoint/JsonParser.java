package trackpoint;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal hand-written JSON parser, scoped to the exact shape of the Lab 3
 * dataset: a top-level array of records, where each record is itself an array
 * of 10 quoted scalars followed by a radar array of [int, int] pairs.
 *
 * Why hand-written: the lab is best done without external dependencies (Lab 2
 * followed that same pattern), and a full JSON library would be overkill when
 * the grammar we have to accept is this narrow.
 *
 * The parser is a single-pass recursive-descent walker. It never copies the
 * entire input, just keeps an index into the char[] buffer. Time complexity
 * is O(N) in the number of input characters; space is O(R) for the resulting
 * record list (where R = number of records).
 */
public final class JsonParser {

    private final char[] buf;
    private int pos;

    private JsonParser(char[] buf) {
        this.buf = buf;
        this.pos = 0;
    }

    /** Parse a single day's JSON file into a list of TrackPoint records. */
    public static List<TrackPoint> parseDayFile(Path file, int dayNumber) throws IOException {
        String text = Files.readString(file);
        return new JsonParser(text.toCharArray()).parseRecordArray(dayNumber);
    }

    private List<TrackPoint> parseRecordArray(int dayNumber) {
        skipWhitespace();
        expect('[');
        List<TrackPoint> records = new ArrayList<>(60_000);
        skipWhitespace();
        if (peek() == ']') {
            pos++;
            return records;
        }
        while (true) {
            records.add(parseRecord(dayNumber));
            skipWhitespace();
            char c = next();
            if (c == ',') {
                skipWhitespace();
                continue;
            }
            if (c == ']') return records;
            throw new IllegalStateException("Expected ',' or ']' between records at pos " + (pos - 1));
        }
    }

    private TrackPoint parseRecord(int dayNumber) {
        skipWhitespace();
        expect('[');

        long timestamp     = Long.parseLong(parseQuotedString());
        skipComma();
        double distance    = Double.parseDouble(parseQuotedString());
        skipComma();
        int heartRate      = Integer.parseInt(parseQuotedString());
        skipComma();
        double speed       = Double.parseDouble(parseQuotedString());
        skipComma();
        double altitude    = Double.parseDouble(parseQuotedString());
        skipComma();
        double latitude    = Double.parseDouble(parseQuotedString());
        skipComma();
        double longitude   = Double.parseDouble(parseQuotedString());
        skipComma();
        int power          = Integer.parseInt(parseQuotedString());
        skipComma();
        int cadence        = Integer.parseInt(parseQuotedString());
        skipComma();
        double temperature = Double.parseDouble(parseQuotedString());
        skipComma();
        int[][] radar      = parseRadarArray();

        skipWhitespace();
        expect(']');

        return new TrackPoint(
            timestamp, distance, heartRate, speed, altitude,
            latitude, longitude, power, cadence, temperature,
            radar, dayNumber
        );
    }

    private int[][] parseRadarArray() {
        skipWhitespace();
        expect('[');
        skipWhitespace();
        if (peek() == ']') { pos++; return new int[0][]; }

        List<int[]> hits = new ArrayList<>(2);
        while (true) {
            int[] hit = parseRadarHit();
            if (hit != null) hits.add(hit);
            skipWhitespace();
            char c = next();
            if (c == ',') { skipWhitespace(); continue; }
            if (c == ']') break;
            throw new IllegalStateException("Expected ',' or ']' inside radar array at pos " + (pos - 1));
        }
        return hits.toArray(new int[0][]);
    }

    /**
     * Parse one radar entry. Most are [distanceBehind, approachSpeed], but the
     * dataset also contains single-value sentinel entries like [-1] which mean
     * "radar active, no car detected". We accept either shape and return null
     * for sentinel entries so the caller can drop them.
     */
    private int[] parseRadarHit() {
        skipWhitespace();
        expect('[');
        skipWhitespace();
        int first = parseBareInt();
        skipWhitespace();
        if (peek() == ']') {
            pos++;
            return null;
        }
        expect(',');
        skipWhitespace();
        int second = parseBareInt();
        skipWhitespace();
        expect(']');
        return new int[] { first, second };
    }

    private String parseQuotedString() {
        skipWhitespace();
        expect('"');
        int start = pos;
        while (pos < buf.length && buf[pos] != '"') pos++;
        if (pos >= buf.length) throw new IllegalStateException("Unterminated string at pos " + start);
        String s = new String(buf, start, pos - start);
        pos++;
        return s;
    }

    private int parseBareInt() {
        skipWhitespace();
        int start = pos;
        if (pos < buf.length && (buf[pos] == '-' || buf[pos] == '+')) pos++;
        while (pos < buf.length && buf[pos] >= '0' && buf[pos] <= '9') pos++;
        if (start == pos) throw new IllegalStateException("Expected integer at pos " + start);
        return Integer.parseInt(new String(buf, start, pos - start));
    }

    private void skipComma() {
        skipWhitespace();
        expect(',');
    }

    private void skipWhitespace() {
        while (pos < buf.length) {
            char c = buf[pos];
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') pos++;
            else return;
        }
    }

    private void expect(char c) {
        if (pos >= buf.length || buf[pos] != c) {
            throw new IllegalStateException("Expected '" + c + "' at pos " + pos
                + " but found " + (pos >= buf.length ? "EOF" : "'" + buf[pos] + "'"));
        }
        pos++;
    }

    private char next() {
        if (pos >= buf.length) throw new IllegalStateException("Unexpected EOF");
        return buf[pos++];
    }

    private char peek() {
        if (pos >= buf.length) throw new IllegalStateException("Unexpected EOF");
        return buf[pos];
    }
}
