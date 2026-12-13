package com.loganalyzer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a log file and turns each line into a {@link LogEntry}.
 *
 * Supports the common Apache/Nginx access log format, for example:
 * 192.168.1.10 - - [10/Oct/2026:13:55:36 +0000] "GET /index.html HTTP/1.1" 200 2326
 */
public class LogParser {

    // Groups: 1=ip 2=timestamp 3=method 4=path 5=status 6=bytes
    private static final Pattern LINE_PATTERN = Pattern.compile(
            "^(\\S+) \\S+ \\S+ \\[([^\\]]+)] \"(\\S+) (\\S+)[^\"]*\" (\\d{3}) (\\d+|-).*$");

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    private int skippedLines = 0;

    /** Parses a single line. Returns empty if the line is malformed. */
    public Optional<LogEntry> parseLine(String line) {
        Matcher m = LINE_PATTERN.matcher(line);
        if (!m.matches()) {
            return Optional.empty();
        }
        try {
            String bytesText = m.group(6);
            long bytes = bytesText.equals("-") ? 0 : Long.parseLong(bytesText);
            return Optional.of(new LogEntry(
                    m.group(1),
                    ZonedDateTime.parse(m.group(2), TIME_FORMAT),
                    m.group(3),
                    m.group(4),
                    Integer.parseInt(m.group(5)),
                    bytes));
        } catch (RuntimeException e) {
            // Bad date or number: treat the line as malformed instead of crashing.
            return Optional.empty();
        }
    }

    /** Parses a whole file; malformed lines are counted and skipped. */
    public List<LogEntry> parseFile(Path file) throws IOException {
        return parseLines(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    /** Parses lines already in memory (used by the web upload). */
    public List<LogEntry> parseLines(List<String> lines) {
        List<LogEntry> entries = new ArrayList<>();
        skippedLines = 0;
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            Optional<LogEntry> entry = parseLine(line);
            if (entry.isPresent()) {
                entries.add(entry.get());
            } else {
                skippedLines++;
            }
        }
        return entries;
    }

    public int getSkippedLines() {
        return skippedLines;
    }
}
