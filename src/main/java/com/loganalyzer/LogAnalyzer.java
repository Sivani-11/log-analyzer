package com.loganalyzer;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Computes statistics from a list of log entries using Java Streams.
 */
public class LogAnalyzer {

    private final List<LogEntry> entries;

    public LogAnalyzer(List<LogEntry> entries) {
        this.entries = entries;
    }

    public int totalRequests() {
        return entries.size();
    }

    public long totalBytes() {
        return entries.stream().mapToLong(LogEntry::bytes).sum();
    }

    public long errorCount() {
        return entries.stream().filter(LogEntry::isError).count();
    }

    public long serverErrorCount() {
        return entries.stream().filter(LogEntry::isServerError).count();
    }

    /** Percentage of requests that ended in a 4xx/5xx status. */
    public double errorRatePercent() {
        return entries.isEmpty() ? 0 : errorCount() * 100.0 / entries.size();
    }

    public long uniqueIps() {
        return entries.stream().map(LogEntry::ip).distinct().count();
    }

    /** How many requests per status code, sorted by code (200, 404, 500...). */
    public Map<Integer, Long> statusBreakdown() {
        return entries.stream().collect(
                Collectors.groupingBy(LogEntry::status, TreeMap::new, Collectors.counting()));
    }

    /** How many requests per HTTP method (GET, POST...). */
    public Map<String, Long> methodBreakdown() {
        return topN(LogEntry::method, Integer.MAX_VALUE, entries);
    }

    public Map<String, Long> topIps(int n) {
        return topN(LogEntry::ip, n, entries);
    }

    public Map<String, Long> topPaths(int n) {
        return topN(LogEntry::path, n, entries);
    }

    /** Most requested paths that returned an error (e.g. broken links). */
    public Map<String, Long> topErrorPaths(int n) {
        List<LogEntry> errors = entries.stream().filter(LogEntry::isError).toList();
        return topN(LogEntry::path, n, errors);
    }

    /** Requests per hour of the day (0-23), to spot peak traffic times. */
    public Map<Integer, Long> requestsByHour() {
        return entries.stream().collect(
                Collectors.groupingBy(e -> e.timestamp().getHour(), TreeMap::new, Collectors.counting()));
    }

    /**
     * Generic helper: group entries by some key, count each group,
     * sort from most to least frequent and keep the first n.
     */
    private static <K> Map<K, Long> topN(Function<LogEntry, K> keyFn, int n, List<LogEntry> source) {
        return source.stream()
                .collect(Collectors.groupingBy(keyFn, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<K, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(n)
                .collect(Collectors.toMap(
                        Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
    }
}
