package com.loganalyzer;

import java.util.Map;

/**
 * Prints the analysis results as a readable text report in the terminal.
 */
public class ReportPrinter {

    private static final int BAR_WIDTH = 30;

    public static void print(String fileName, LogAnalyzer a, int skippedLines, int topN) {
        System.out.println("==================================================");
        System.out.println(" LOG ANALYSIS REPORT: " + fileName);
        System.out.println("==================================================");
        System.out.printf("Total requests   : %d%n", a.totalRequests());
        System.out.printf("Unique visitors  : %d (by IP)%n", a.uniqueIps());
        System.out.printf("Data transferred : %s%n", humanBytes(a.totalBytes()));
        System.out.printf("Errors (4xx/5xx) : %d (%.1f%%)%n", a.errorCount(), a.errorRatePercent());
        System.out.printf("Server errors    : %d (5xx)%n", a.serverErrorCount());
        if (skippedLines > 0) {
            System.out.printf("Skipped lines    : %d (could not be parsed)%n", skippedLines);
        }

        printSection("STATUS CODES", a.statusBreakdown(), a.totalRequests());
        printSection("HTTP METHODS", a.methodBreakdown(), a.totalRequests());
        printSection("TOP " + topN + " IP ADDRESSES", a.topIps(topN), a.totalRequests());
        printSection("TOP " + topN + " REQUESTED PATHS", a.topPaths(topN), a.totalRequests());
        printSection("TOP " + topN + " PATHS WITH ERRORS", a.topErrorPaths(topN), a.totalRequests());
        printSection("TRAFFIC BY HOUR", a.requestsByHour(), a.totalRequests());
    }

    private static <K> void printSection(String title, Map<K, Long> data, int total) {
        System.out.println();
        System.out.println("--- " + title + " ---");
        if (data.isEmpty()) {
            System.out.println("(none)");
            return;
        }
        long max = data.values().stream().mapToLong(Long::longValue).max().orElse(1);
        for (Map.Entry<K, Long> e : data.entrySet()) {
            int bar = (int) Math.max(1, e.getValue() * BAR_WIDTH / max);
            System.out.printf("%-28s %6d  %5.1f%%  %s%n",
                    e.getKey(), e.getValue(), e.getValue() * 100.0 / total, "#".repeat(bar));
        }
    }

    private static String humanBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format("%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format("%.1f MB", mb);
        return String.format("%.2f GB", mb / 1024.0);
    }
}
