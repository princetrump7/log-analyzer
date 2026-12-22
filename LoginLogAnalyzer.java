import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Counts failed sign-ins by source address in a simple practice log.
 * Log format: timestamp,address,result (one event per line).
 */
public class LoginLogAnalyzer {
    private static final Path DEFAULT_LOG = Path.of("practice-log.txt");
    private static final int DEFAULT_THRESHOLD = 3;

    public static void main(String[] args) {
        if (args.length > 2) {
            printUsage();
            return;
        }

        Path logFile = args.length >= 1 ? Path.of(args[0]) : DEFAULT_LOG;
        int threshold = DEFAULT_THRESHOLD;

        if (args.length == 2) {
            try {
                threshold = Integer.parseInt(args[1]);
                if (threshold < 1) {
                    System.out.println("Error: the threshold must be at least 1.");
                    printUsage();
                    return;
                }
            } catch (NumberFormatException exception) {
                System.out.println("Error: the threshold must be a whole number.");
                printUsage();
                return;
            }
        }

        if (!Files.isRegularFile(logFile)) {
            System.out.println("Error: cannot find a log file at " + logFile.toAbsolutePath());
            System.out.println("Run from the project folder or pass the log file path as an argument.");
            return;
        }

        Map<String, Integer> failuresByAddress = new HashMap<>();
        int totalFailures = 0;
        int skippedRows = 0;

        try (BufferedReader reader = Files.newBufferedReader(logFile, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                // Accept UTF-8 logs exported with a byte order mark.
                if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                String trimmedLine = line.trim();
                if (trimmedLine.isEmpty() || trimmedLine.startsWith("#")) {
                    continue;
                }

                String[] fields = trimmedLine.split(",", -1);
                if (fields.length != 3
                        || fields[0].trim().isEmpty()
                        || fields[1].trim().isEmpty()
                        || fields[2].trim().isEmpty()) {
                    skippedRows++;
                    System.out.println("Skipping malformed row " + lineNumber + ".");
                    continue;
                }

                String address = fields[1].trim();
                String result = fields[2].trim().toUpperCase(Locale.ROOT);
                if (!result.equals("FAILED") && !result.equals("SUCCESS")) {
                    skippedRows++;
                    System.out.println("Skipping row " + lineNumber
                            + ": result must be FAILED or SUCCESS.");
                    continue;
                }

                if (result.equals("FAILED")) {
                    failuresByAddress.merge(address, 1, Integer::sum);
                    totalFailures++;
                }
            }
        } catch (IOException exception) {
            System.out.println("Error reading the log: " + exception.getMessage());
            return;
        }

        System.out.println("\nLogin Log Analyzer");
        System.out.println("Log file: " + logFile);
        System.out.println("Repeated-failure threshold: " + threshold);
        System.out.println("\nFailed attempts per address:");

        List<Map.Entry<String, Integer>> entries = new ArrayList<>(failuresByAddress.entrySet());
        entries.sort(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey()));

        if (entries.isEmpty()) {
            System.out.println("  No failed attempts found.");
        } else {
            for (Map.Entry<String, Integer> entry : entries) {
                String flag = entry.getValue() >= threshold ? "  <-- REPEATED FAILURES" : "";
                System.out.printf("  %s: %d%s%n", entry.getKey(), entry.getValue(), flag);
            }
        }

        System.out.println("\nTotal failed attempts: " + totalFailures);
        if (skippedRows > 0) {
            System.out.println("Rows skipped: " + skippedRows);
        }
    }

    private static void printUsage() {
        System.out.println("Usage: java LoginLogAnalyzer [log-file] [threshold]");
        System.out.println("Example: java LoginLogAnalyzer practice-log.txt 3");
    }
}
