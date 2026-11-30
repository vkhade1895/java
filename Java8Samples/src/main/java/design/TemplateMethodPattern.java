package design;

import java.util.List;
import java.util.regex.Pattern;

/**
 * The Template Method pattern: a parent class fixes the steps of a job (read, parse, save), and
 * each child class writes only the step that is different (parse).
 *
 * <p>Keywords: Template Method pattern, abstract class, final method, hook method, inheritance,
 * AbstractList, HttpServlet, JdbcTemplate, callback.
 *
 * <p>First written: 2026-12-01.
 */
public class TemplateMethodPattern {

    // The problem: a CSV importer and a JSON importer both read the file, parse it and save
    // the rows. Only the parse step is different. If both classes copy all the steps, every
    // bug must be fixed twice, and one class may end up doing the steps in a different order.

    abstract static class FileImporter {

        // The template method. It is final, so a child class can't change the steps or their
        // order. It can only fill in the steps it is allowed to.
        final String importFile(String fileText) {
            String text = read(fileText);         // 1. a hook: it has a default body
            List<String> names = parse(text);     // 2. abstract: every child class must write it
            return save(names);                   // 3. the same for every importer
        }

        // A hook method: it has a default body, and a child class MAY override it (for
        // example to read from S3 instead), but it doesn't have to. Here the "file" is
        // already in memory, so reading only trims the text.
        String read(String fileText) {
            return fileText.strip();
        }

        abstract List<String> parse(String text);

        // Private, so no child class can change it. A real importer would write to a database.
        private String save(List<String> names) {
            return "saved " + names.size() + " rows " + names;
        }
    }

    // Each child class writes only parse().
    static class CsvImporter extends FileImporter {
        @Override
        List<String> parse(String text) {
            return text.lines()
                    .skip(1)                               // skip the header line "name,age"
                    .map(line -> line.split(",")[0])       // the name is the first column
                    .toList();
        }
    }

    static class JsonImporter extends FileImporter {
        // A real app would use a JSON library such as Jackson. A regex keeps this example short.
        private static final Pattern NAME = Pattern.compile("\"name\":\"([^\"]*)\"");

        @Override
        List<String> parse(String text) {
            return NAME.matcher(text).results().map(match -> match.group(1)).toList();
        }
    }

    // In the JDK:
    //   AbstractList: you write only get() and size(), and it gives you contains(), indexOf(),
    //   iterator() and more, all built on those two methods.
    //   HttpServlet.service() is a template method: it looks at the HTTP method and calls
    //   doGet(), doPost() and so on. These are hooks: by default they answer "405 Method Not
    //   Allowed", and you override only the ones you need.
    // In Spring: JdbcTemplate does the fixed steps (get a connection, run the SQL, turn errors
    // into Spring exceptions, close everything) and calls your RowMapper for the one step that
    // changes: turning a row into an object. Same idea, but with a callback (a lambda) instead
    // of a child class. That's composition, like the Strategy pattern, and easier to test.

    public static void main(String[] args) {
        FileImporter csv = new CsvImporter();
        System.out.println("CSV: " + csv.importFile("name,age\nAsha,30\nRavi,25\n"));
        // CSV: saved 2 rows [Asha, Ravi]

        FileImporter json = new JsonImporter();
        String jsonText = "[{\"name\":\"Meera\",\"age\":28}, {\"name\":\"John\",\"age\":41}]";
        System.out.println("JSON: " + json.importFile(jsonText));
        // JSON: saved 2 rows [Meera, John]
    }
}
