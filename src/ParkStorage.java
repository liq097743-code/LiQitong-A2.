import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Stores UTF-8 records and restores valid data while reporting invalid records. */
public final class ParkStorage {

    private static final String HEADER = "PARK\t1";

    private ParkStorage() {
    }

    /**
     * A restored park and read status; successful reads may still contain skipped-record diagnostics.
     * @param park park to use
     * @param fileRead whether reading and header validation succeeded
     * @param diagnostics reported recovery errors
     */
    public record LoadResult(Park park, boolean fileRead, List<String> diagnostics) {

        /**
         * Copies diagnostics so callers cannot change the returned error list.
         * @param park park to use
         * @param fileRead whether reading and header validation succeeded
         * @param diagnostics reported recovery errors
         */
        public LoadResult {
            diagnostics = List.copyOf(diagnostics);
        }
    }

    /**
     * Writes a temporary file before replacing the target. For a consistent whole-park snapshot, wait for running tasks to finish first.
     * @param park park to use
     * @param path save-file path
     * @return true if saved, false if writing fails
     */
    public static boolean save(Park park, Path path) {
        Path temp = null;
        try {
            Path target = path.toAbsolutePath();
            temp = Files.createTempFile(target.getParent(), "park-", ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(HEADER);
                writer.newLine();
                for (Attraction a : park.getAttractions()) {
                    synchronized (a) {
                        write(writer, "A", a.getClass().getSimpleName(), a.getId(), a.getName(), "" + a.getCapacity(), "" + a.getCompletedRounds());
                        if (a.getOperator() != null) {
                            writeEmployee(writer, "O", a.getId(), a.getOperator());
                        }
                        for (Visitor v : a.getWaitingVisitors()) {
                            writeVisitor(writer, "Q", a.getId(), v);
                        }
                        for (Visitor v : a.getHistory()) {
                            writeVisitor(writer, "H", a.getId(), v);
                        }
                        if (a instanceof Ride ride) {
                            writeInspections(writer, ride.getInspectionRecords());
                        }
                    }
                }
                for (Toilet t : park.getToilets()) {
                    synchronized (t) {
                        write(writer, "T", t.getId(), t.getName());
                        writeInspections(writer, t.getInspectionRecords());
                    }
                }
            }
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            System.out.println("Saved: " + target);
            return true;
        } catch (IOException | SecurityException ex) {
            System.out.println("Save failed: " + path + "；" + ex.getMessage());
            return false;
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ex) {
                    System.out.println("Temporary file cleanup failed: " + ex.getMessage());
                }
            }
        }
    }

    /**
     * Restores facility definitions before associated records; invalid records are reported and skipped.
     * @param path save-file path
     * @return restored park, file-read status and diagnostics
     */
    public static LoadResult load(Path path) {
        Park park = new Park();
        List<String> diagnostics = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            if (!HEADER.equals(reader.readLine())) {
                diagnostic(diagnostics, "Invalid file header or version; cannot load: " + path);
                return new LoadResult(park, false, diagnostics);
            }
            String line;
            int number = 1;
            while ((line = reader.readLine()) != null) {
                number++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    lines.add(new Line(number, decode(line)));
                } catch (IllegalArgumentException ex) {
                    diagnostic(diagnostics, "Line " + number + " decoding error: " + ex.getMessage());
                }
            }
        } catch (IOException | SecurityException ex) {
            diagnostic(diagnostics, "File read failed: " + path + "；" + ex.getMessage());
            return new LoadResult(park, false, diagnostics);
        }
        for (int pass = 0; pass < 2; pass++) {
            for (Line line : lines) {
                String[] f = line.fields();
                boolean definition = f[0].equals("A") || f[0].equals("T");
                if (definition != (pass == 0)) {
                    continue;
                }
                try {
                    restore(park, f);
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    diagnostic(diagnostics, "Line " + line.number() + " skipped: " + ex.getMessage());
                }
            }
        }
        System.out.println("Loaded: attractions=" + park.getAttractions().size() + ", toilets=" + park.getToilets().size() + ", invalid records=" + diagnostics.size());
        return new LoadResult(park, true, diagnostics);
    }

    /** Restores a record after checking its fields and required associations. */
    private static void restore(Park park, String[] f) {
        switch(f[0]) {
            case "A" ->
                {
                    length(f, 6);
                    int capacity = Integer.parseInt(f[4]);
                    long rounds = Long.parseLong(f[5]);
                    Attraction a = switch(f[1]) {
                        case "Ride" ->
                            new Ride(f[2], f[3], capacity);
                        case "Show" ->
                            new Show(f[2], f[3], capacity);
                        default ->
                            throw new IllegalArgumentException("Unknown attraction type: " + f[1]);
                    };
                    a.restoreState(rounds, null);
                    if (!park.register(a)) {
                        throw new IllegalArgumentException("Duplicate facility ID: " + f[2]);
                    }
                }
            case "T" ->
                {
                    length(f, 3);
                    if (!park.register(new Toilet(f[1], f[2]))) {
                        throw new IllegalArgumentException("Duplicate toilet ID");
                    }
                }
            case "O" ->
                {
                    length(f, 6);
                    Employee e = employee(f, 2);
                    Attraction a = attraction(park, f[1]);
                    if (a.getOperator() != null) {
                        throw new IllegalArgumentException("Duplicate operator record");
                    }
                    a.restoreState(a.getCompletedRounds(), e);
                }
            case "Q", "H" ->
                {
                    length(f, 6);
                    Visitor v = new Visitor(f[2], f[3], Integer.parseInt(f[4]), f[5]);
                    attraction(park, f[1]).restoreVisitor(v, f[0].equals("H"));
                }
            case "I" ->
                {
                    length(f, 8);
                    Employee e = employee(f, 2);
                    if (!f[6].equals("true") && !f[6].equals("false")) {
                        throw new IllegalArgumentException("Invalid inspection completion flag");
                    }
                    boolean completed = Boolean.parseBoolean(f[6]);
                    Object target = park.getAttractions().stream().filter(a -> a.getId().equals(f[1])).map(a -> (Object) a).findFirst().orElseGet(() -> park.findToilet(f[1]).orElse(null));
                    if (target instanceof Ride ride) {
                        ride.restoreInspection(e, completed, f[7]);
                    } else if (target instanceof Toilet toilet) {
                        toilet.restoreInspection(e, completed, f[7]);
                    } else {
                        throw new IllegalArgumentException("Inspection target is missing or does not support inspections: " + f[1]);
                    }
                }
            default ->
                throw new IllegalArgumentException("Unknown record type: " + f[0]);
        }
    }

    private static Attraction attraction(Park park, String id) {
        return park.findAttraction(id).orElseThrow(() -> new IllegalArgumentException("Referenced facility does not exist: " + id));
    }

    private static Employee employee(String[] f, int offset) {
        return new Employee(f[offset], f[offset + 1], Integer.parseInt(f[offset + 2]), f[offset + 3]);
    }

    private static void length(String[] fields, int expected) {
        if (fields.length != expected) {
            throw new IllegalArgumentException("Incorrect field count; expected " + expected + " fields, got " + fields.length);
        }
    }

    private static void writeEmployee(BufferedWriter writer, String tag, String id, Employee e) throws IOException {
        write(writer, tag, id, e.getId(), e.getName(), "" + e.getAge(), e.getPosition());
    }

    private static void writeVisitor(BufferedWriter writer, String tag, String id, Visitor v) throws IOException {
        write(writer, tag, id, v.getId(), v.getName(), "" + v.getAge(), v.getTicketType());
    }

    private static void writeInspections(BufferedWriter writer, List<InspectionRecord> records) throws IOException {
        for (InspectionRecord r : records) {
            Employee e = r.inspector();
            write(writer, "I", r.targetId(), e.getId(), e.getName(), "" + e.getAge(), e.getPosition(), "" + r.completed(), r.result());
        }
    }

    /** Encodes fields as UTF-8 Base64 separated by tabs; this is not encryption. */
    static String encode(String tag, String... fields) {
        StringBuilder line = new StringBuilder(tag);
        for (String field : fields) {
            line.append('\t').append(Base64.getEncoder().encodeToString(field.getBytes(StandardCharsets.UTF_8)));
        }
        return line.toString();
    }

    private static void write(BufferedWriter writer, String tag, String... fields) throws IOException {
        writer.write(encode(tag, fields));
        writer.newLine();
    }

    /** Preserves empty fields so incomplete records can be detected. */
    private static String[] decode(String line) {
        String[] f = line.split("\t", -1);
        for (int i = 1; i < f.length; i++) {
            f[i] = new String(Base64.getDecoder().decode(f[i]), StandardCharsets.UTF_8);
        }
        return f;
    }

    private static void diagnostic(List<String> diagnostics, String message) {
        diagnostics.add(message);
        System.out.println("[Recovery] " + message);
    }

    /**
     * Decoded fields together with their original file line number.
     * @param number original file line number
     * @param fields record fields
     */
    private record Line(int number, String[] fields) {
    }
}
