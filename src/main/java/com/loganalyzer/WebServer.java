package com.loganalyzer;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Small local web server (JDK built-in, no frameworks).
 *   GET  /         -> the web page
 *   POST /analyze  -> body = log file contents, returns the report as JSON
 *   GET  /sample   -> analyzes sample-logs/access.log
 * It only listens on localhost, so nobody else on the network can reach it.
 */
public class WebServer {

    private static final int MAX_UPLOAD_BYTES = 50 * 1024 * 1024;
    private static final int TOP_N = 8;

    public static void start(int port) throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);

        server.createContext("/", ex -> {
            if (!ex.getRequestURI().getPath().equals("/")) {
                send(ex, 404, "text/plain; charset=utf-8", "Not found");
                return;
            }
            send(ex, 200, "text/html; charset=utf-8", loadPage());
        });

        server.createContext("/analyze", ex -> {
            if (!ex.getRequestMethod().equals("POST")) {
                send(ex, 405, "application/json", ReportJson.error("Use POST"));
                return;
            }
            byte[] body = ex.getRequestBody().readNBytes(MAX_UPLOAD_BYTES + 1);
            if (body.length > MAX_UPLOAD_BYTES) {
                send(ex, 413, "application/json", ReportJson.error("File is larger than 50 MB"));
                return;
            }
            String header = ex.getRequestHeaders().getFirst("X-File-Name");
            String name = header == null ? "uploaded.log" : URLDecoder.decode(header, StandardCharsets.UTF_8);
            List<String> lines = new String(body, StandardCharsets.UTF_8).lines().toList();
            respond(ex, name, lines);
        });

        server.createContext("/sample", ex -> {
            Path sample = Path.of("sample-logs/access.log");
            if (!Files.isReadable(sample)) {
                send(ex, 404, "application/json",
                        ReportJson.error("sample-logs/access.log not found. Run the server from the project folder."));
                return;
            }
            respond(ex, "access.log (sample)", Files.readAllLines(sample, StandardCharsets.UTF_8));
        });

        server.start();
        System.out.println("Log Analyzer web interface running at http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop.");
    }

    private static void respond(HttpExchange ex, String name, List<String> lines) throws IOException {
        LogParser parser = new LogParser();
        List<LogEntry> entries = parser.parseLines(lines);
        if (entries.isEmpty()) {
            send(ex, 400, "application/json",
                    ReportJson.error("No valid log lines found. Expected Apache/Nginx access log format."));
            return;
        }
        String json = ReportJson.build(name, new LogAnalyzer(entries), parser.getSkippedLines(), TOP_N);
        send(ex, 200, "application/json; charset=utf-8", json);
    }

    /** Loads the page from the classpath (jar) or from the source folder. */
    private static String loadPage() throws IOException {
        try (InputStream in = WebServer.class.getResourceAsStream("/web/index.html")) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        return Files.readString(Path.of("src/main/resources/web/index.html"));
    }

    private static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
