package com.loganalyzer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Entry point.
 * Usage: java -jar log-analyzer.jar <log-file> [--top N]
 * Web:   java -jar log-analyzer.jar --web [port]
 */
public class Main {

    public static void main(String[] args) {
        // Web mode: java -cp out com.loganalyzer.Main --web [port]
        if (args.length > 0 && args[0].equals("--web")) {
            int port = 8080;
            if (args.length > 1) {
                try {
                    port = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    System.err.println("Invalid port, using 8080.");
                }
            }
            try {
                WebServer.start(port);
            } catch (IOException e) {
                System.err.println("Could not start web server: " + e.getMessage());
                System.exit(5);
            }
            return;
        }

        if (args.length < 1) {
            System.out.println("Usage: java -jar log-analyzer.jar <log-file> [--top N]");
            System.out.println("   or: java -jar log-analyzer.jar --web [port]   (browser interface)");
            System.out.println("Example: java -jar log-analyzer.jar sample-logs/access.log --top 5");
            System.exit(1);
        }

        Path file = Path.of(args[0]);
        int topN = 5;
        for (int i = 1; i < args.length - 1; i++) {
            if (args[i].equals("--top")) {
                try {
                    topN = Math.max(1, Integer.parseInt(args[i + 1]));
                } catch (NumberFormatException e) {
                    System.err.println("--top needs a number, using default of 5.");
                }
            }
        }

        if (!Files.isReadable(file)) {
            System.err.println("Cannot read file: " + file);
            System.exit(2);
        }

        try {
            LogParser parser = new LogParser();
            List<LogEntry> entries = parser.parseFile(file);
            if (entries.isEmpty()) {
                System.err.println("No valid log lines found. Expected Apache/Nginx access log format.");
                System.exit(3);
            }
            LogAnalyzer analyzer = new LogAnalyzer(entries);
            ReportPrinter.print(file.getFileName().toString(), analyzer, parser.getSkippedLines(), topN);
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            System.exit(4);
        }
    }
}
