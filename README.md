# Log File Analyzer (Java)

A command-line tool that reads a web server access log (Apache / Nginx format) and prints a summary report: traffic, errors, top visitors, most requested pages, and busiest hours.

Built with core Java 17 (no external libraries): file I/O, regular expressions, the `java.time` API, records, and Streams.

## Features

- Parses Apache/Nginx "common log format" lines using a regex
- Skips and counts malformed lines instead of crashing
- Total requests, unique IPs, bytes transferred
- Status code breakdown (200, 404, 500, ...)
- HTTP method breakdown (GET, POST, ...)
- Top N IP addresses, requested paths, and paths that return errors
- Traffic by hour of day (finds peak times)
- Error rate (4xx and 5xx) and server error count (5xx)
- **Web interface**: upload a log file in the browser and see stats and charts (built-in Java web server, no frameworks)

## Project structure

```
log-analyzer/
├── pom.xml
├── sample-logs/access.log        <- sample data to try it out
└── src/main/java/com/loganalyzer/
    ├── Main.java                 <- reads arguments, wires everything together
    ├── LogEntry.java             <- one parsed log line (a Java record)
    ├── LogParser.java            <- regex parsing, file reading
    ├── LogAnalyzer.java          <- statistics using Streams
    ├── ReportPrinter.java        <- formats the terminal report
    ├── ReportJson.java           <- builds the JSON sent to the web page
    └── WebServer.java            <- local web server (JDK built-in HttpServer)
src/main/resources/web/index.html <- the web page (HTML, CSS, JavaScript)
```

## How to run

You need **JDK 17 or newer** (check with `java -version` and `javac -version`).

### Option 1: plain Java (no Maven needed)

```bash
mkdir out
javac -d out src/main/java/com/loganalyzer/*.java
java -cp out com.loganalyzer.Main sample-logs/access.log --top 5
```

On Windows PowerShell, use this to compile instead:

```powershell
mkdir out
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out com.loganalyzer.Main sample-logs/access.log --top 5
```

### Option 2: Maven

```bash
mvn clean package
java -jar target/log-analyzer-1.0.0.jar sample-logs/access.log --top 5
```

### Web interface (browser)

After compiling (Option 1 above), start the web server from the project folder:

```bash
java -cp out com.loganalyzer.Main --web
```

With Maven, use `java -jar target/log-analyzer-1.0.0.jar --web`.

Then open **http://localhost:8080**, drag a log file onto the page (or click "Try the sample log"), and the report appears with charts. Use `--web 9000` for a different port. The server only listens on your own computer, and files are processed locally.

### Command-line usage

```
java -jar log-analyzer.jar <log-file> [--top N]
```

`--top N` controls how many rows appear in the "Top" sections (default 5).

## Sample output

```
==================================================
 LOG ANALYSIS REPORT: access.log
==================================================
Total requests   : 300
Unique visitors  : 8 (by IP)
Data transferred : 6.3 MB
Errors (4xx/5xx) : 34 (11.3%)
Server errors    : 4 (5xx)
Skipped lines    : 1 (could not be parsed)

--- STATUS CODES ---
200                             258   86.0%  ##############################
404                              18    6.0%  ##
...
```

## How it works

1. `LogParser` reads the file line by line and matches each line against a regular expression to extract the IP, timestamp, method, path, status code and bytes.
2. Each valid line becomes a `LogEntry` object. Invalid lines are counted and skipped.
3. `LogAnalyzer` uses Java Streams (`groupingBy`, `counting`, `sorted`) to compute the statistics.
4. `ReportPrinter` prints the results as a text report with simple bar charts.
5. In web mode, `WebServer` receives the uploaded file, runs the same parser and analyzer, and sends the results as JSON (`ReportJson`). The page in `index.html` draws the charts with plain HTML and CSS.

## Ideas for future improvements

- Live tail mode that refreshes the web page as the log grows
- Unit tests with JUnit 5 for `LogParser` and `LogAnalyzer`
- Filter by date range or status code (`--from`, `--status 500`)
- Export the report to CSV or JSON
- Detect suspicious IPs (too many 401/403/404 responses)
- Support more log formats (e.g. application logs with INFO/WARN/ERROR levels)

## Author

Your Name | your.email@example.com | github.com/your-username
