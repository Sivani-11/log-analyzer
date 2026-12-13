package com.loganalyzer;

import java.util.Map;

/**
 * Turns the analysis results into a JSON string for the web page.
 * Written by hand so the project needs no external libraries.
 */
public class ReportJson {

    public static String build(String fileName, LogAnalyzer a, int skipped, int top) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"fileName\":").append(quote(fileName));
        sb.append(",\"totalRequests\":").append(a.totalRequests());
        sb.append(",\"uniqueIps\":").append(a.uniqueIps());
        sb.append(",\"totalBytes\":").append(a.totalBytes());
        sb.append(",\"errorCount\":").append(a.errorCount());
        sb.append(",\"errorRate\":").append(String.format("%.1f", a.errorRatePercent()));
        sb.append(",\"serverErrors\":").append(a.serverErrorCount());
        sb.append(",\"skippedLines\":").append(skipped);
        sb.append(",\"status\":").append(list(a.statusBreakdown()));
        sb.append(",\"methods\":").append(list(a.methodBreakdown()));
        sb.append(",\"topIps\":").append(list(a.topIps(top)));
        sb.append(",\"topPaths\":").append(list(a.topPaths(top)));
        sb.append(",\"topErrorPaths\":").append(list(a.topErrorPaths(top)));
        Map<Integer, Long> hours = a.requestsByHour();
        sb.append(",\"hours\":[");
        for (int h = 0; h < 24; h++) {
            sb.append(h == 0 ? "" : ",").append(hours.getOrDefault(h, 0L));
        }
        sb.append("]}");
        return sb.toString();
    }

    public static String error(String message) {
        return "{\"error\":" + quote(message) + "}";
    }

    private static <K> String list(Map<K, Long> data) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Map.Entry<K, Long> e : data.entrySet()) {
            sb.append(first ? "" : ",");
            sb.append("{\"label\":").append(quote(String.valueOf(e.getKey())));
            sb.append(",\"count\":").append(e.getValue()).append("}");
            first = false;
        }
        return sb.append("]").toString();
    }

    /** Wraps text in quotes and escapes characters JSON does not allow. */
    static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append("\"").toString();
    }
}
