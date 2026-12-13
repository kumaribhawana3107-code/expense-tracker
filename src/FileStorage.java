import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * OOP Concepts: INTERFACE IMPLEMENTATION, POLYMORPHISM, and FILE HANDLING
 * - Implements the Storage interface so it can be used polymorphically
 *   wherever a Storage object is expected.
 * - Uses Java NIO (Files, BufferedReader, BufferedWriter) to persist expenses
 *   to a CSV file (expenses.csv) and reload them when the server starts.
 */
public class FileStorage implements Storage {

    private static final String CSV_HEADER = "title,amount,date,category";
    private final Path filePath;

    public FileStorage(String fileName) {
        this.filePath = Paths.get(fileName);
    }

    @Override
    public void save(List<Expense> expenses) {
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write(CSV_HEADER);
            writer.newLine();

            for (Expense expense : expenses) {
                String line = String.format(
                        Locale.US,
                        "%s,%.2f,%s,%s",
                        escapeCsv(expense.getTitle()),
                        expense.getAmount(),
                        escapeCsv(expense.getDate()),
                        expense.getCategory().name()
                );
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error saving expenses to " + filePath + ": " + e.getMessage());
        }
    }

    @Override
    public List<Expense> load() {
        List<Expense> loaded = new ArrayList<>();

        // On first run, expenses.csv may not exist yet — return an empty list.
        if (!Files.exists(filePath)) {
            return loaded;
        }

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line;
            boolean isFirstLine = true;

            while ((line = reader.readLine()) != null) {
                // Strip UTF-8 BOM if the CSV was edited by a Windows tool like Notepad/Excel
                if (isFirstLine && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                // Skip the CSV header row
                if (isFirstLine && line.trim().equalsIgnoreCase(CSV_HEADER)) {
                    isFirstLine = false;
                    continue;
                }
                isFirstLine = false;

                List<String> fields = parseCsvLine(line);
                if (fields.size() != 4) {
                    continue;
                }

                try {
                    String title = fields.get(0);
                    double amount = Double.parseDouble(fields.get(1));
                    String date = fields.get(2);
                    Category category = Category.valueOf(fields.get(3).trim().toUpperCase(Locale.ROOT));
                    loaded.add(new Expense(title, amount, date, category));
                } catch (RuntimeException e) {
                    System.err.println("Skipping invalid CSV row: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading expenses from " + filePath + ": " + e.getMessage());
        }

        return loaded;
    }

    // Wraps a CSV value in quotes if it contains commas, quotes, or newlines
    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    // Parses one CSV line while respecting quoted fields containing commas
    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    // Two consecutive quotes inside a quoted field represent a literal quote
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
