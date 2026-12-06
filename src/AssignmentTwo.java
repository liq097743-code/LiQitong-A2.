import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Entry point demonstrating eight parts of the amusement park system. */
public final class AssignmentTwo {

    private static int checks;

    private static final Employee OPERATOR = new Employee("1001", "Jing Sun", 28, "Ride Operator");

    private static final Employee INSPECTOR = new Employee("1002", "Inspector Lee", 36, "Safety Inspector");

    private static final Visitor ALICE = new Visitor("2001", "Alex", 20, "Standard Ticket");

    private static final Visitor BOB = new Visitor("2002", "Alex", 20, "Discount Ticket");

    private static final Visitor CAROL = new Visitor("2003", "Carol", 16, "Student Ticket");

    private static final Visitor DAVE = new Visitor("2004", "David", 35, "Standard Ticket");

    private AssignmentTwo() {
    }

    /**
     * Runs all eight demonstrations; a failed check stops the program.
     * @param args optional data directory; defaults to data
     * @throws Exception if file operations or worker tasks fail
     */
    public static void main(String[] args) throws Exception {
        Path dataDirectory = args.length == 0 ? Path.of("data") : Path.of(args[0]);
        Files.createDirectories(dataDirectory);
        // Part 1: people and identity.
        part1People();
        // Part 2: facilities and inspections.
        part2Facilities();
        // Part 3: independent FIFO queues.
        part3Queues();
        // Part 4: history and sorting.
        part4History();
        // Part 5: single-round operation.
        part5Running();
        // Part 6: park registration and totals.
        part6Park();
        // Part 7: file recovery and continued operation.
        part7Storage(dataDirectory);
        // Part 8: concurrent service.
        part8Concurrency();
        System.out.println("\n========== All eight parts completed: " + checks + " automated checks passed ==========");
    }

    /** Demonstrates common details, validation, ID identity and natural visitor order. */
    private static void part1People() {
        heading(1, "Employees and visitors");
        System.out.println(OPERATOR);
        System.out.println(INSPECTOR);
        List<Visitor> people = new ArrayList<>(List.of(ALICE, BOB, CAROL, DAVE));
        people.forEach(System.out::println);
        java.util.Collections.sort(people);
        System.out.println("Sorted by age, then ID: " + people);
        check(people.size() == 4 && people.get(0).equals(CAROL), "Age sorting is correct and retains same-age visitors");
        TreeSet<Visitor> ageSet = new TreeSet<>();
        ageSet.addAll(people);
        check(ageSet.size() == 4, "Sorted sets retain same-age visitors with different IDs");
        Visitor sameId = new Visitor("2001", "Another Name", 25, "Annual Pass");
        System.out.println("Another object with the same ID: " + sameId);
        check(ALICE.equals(sameId) && ALICE.hashCode() == sameId.hashCode(), "Matching visitor IDs identify the same person");
        check(!ALICE.equals(BOB), "Same name with different IDs means different people");
        check(new HashSet<>(List.of(ALICE, sameId, BOB)).size() == 2, "Identity deduplication uses IDs only");
        expectInvalid(() -> new Visitor("abc", "Visitor", 18, "Standard Ticket"), "Nonnumeric IDs are rejected");
        expectInvalid(() -> new Employee("1", " ", 18, "Operator"), "Blank names are rejected");
        expectInvalid(() -> new Visitor("1", "Visitor", 121, "Standard Ticket"), "Invalid ages are rejected");
        expectInvalid(() -> new Visitor("1", "Visitor", 18, ""), "Blank ticket types are rejected");
        expectInvalid(() -> new Employee("1", "Employee", 18, ""), "Blank positions are rejected");
        Visitor editable = new Visitor("0099", "Before Update", 19, "Standard Ticket");
        editable.updateBasicInfo("After Update", 21);
        editable.setTicketType("Annual Pass");
        System.out.println("Valid update: " + editable);
        expectInvalid(() -> editable.updateBasicInfo("Invalid Update", -1), "Age updates are validated");
        expectInvalid(() -> editable.updateBasicInfo(" ", 22), "Name updates are validated");
        expectInvalid(() -> editable.setTicketType(""), "Ticket updates are validated");
        check(editable.getName().equals("After Update") && editable.getAge() == 21 && editable.getTicketType().equals("Annual Pass"), "Invalid updates leave the original information unchanged");
        Employee editableEmployee = new Employee("99", "Employee A", 22, "Ticket Attendant");
        editableEmployee.setPosition("Operator");
        expectInvalid(() -> editableEmployee.setPosition(" "), "Position updates are validated");
        System.out.println("Employee position updated: " + editableEmployee);
    }

    /** Demonstrates facility types, operator changes and the inspection workflow. */
    private static void part2Facilities() {
        heading(2, "Rides, shows and toilets: operators and inspection lifecycle");
        Ride ride = new Ride("R2", "Carousel", 2);
        Show show = new Show("S2", "Happy Theater", 3);
        Toilet toilet = new Toilet("T2", "East Gate Toilet");
        System.out.println(ride);
        System.out.println(show);
        System.out.println(toilet);
        expectInvalid(() -> new Ride("BAD", "Invalid Capacity", 0), "Ride rejects zero capacity");
        expectInvalid(() -> new Show("BAD", "Invalid Capacity", -1), "Show rejects negative capacity");
        for (Attraction a : List.of(ride, show)) {
            a.assignOperator(OPERATOR);
            a.assignOperator(INSPECTOR);
            check(a.getOperator() == INSPECTOR, "Operators can be replaced");
            a.removeOperator();
            check(a.getOperator() == null, "Operators can be removed");
            a.assignOperator(OPERATOR);
        }
        check(!Inspectable.class.isInstance(show), "Show does not support inspections");
        for (Inspectable target : List.<Inspectable>of(ride, toilet)) {
            INSPECTOR.performInspection(target);
            check(!target.isOpen(), "The employee closes different object types through Inspectable");
            INSPECTOR.completeInspection(target, "Inspection through the shared interface passed");
            check(target.isOpen() && target.getInspectionRecords().get(0).inspector() == INSPECTOR, "The employee records results and reopens objects through the same interface");
        }
        ride.enqueue(ALICE);
        check(ride.isOpen() && toilet.isOpen(), "Ride and Toilet are initially open");
        INSPECTOR.performInspection(ride);
        check(!ride.isOpen(), "Ride reports closed status during inspection");
        runChecked(ride, false, 0);
        expectInvalid(() -> OPERATOR.performInspection(ride), "Starting a second active inspection is rejected");
        expectInvalid(() -> INSPECTOR.completeInspection(ride, " "), "A blank result cannot finish an inspection");
        check(!ride.isOpen(), "An invalid result leaves the inspection closed");
        INSPECTOR.completeInspection(ride, "Safety equipment passed inspection");
        check(ride.isOpen(), "Ride reopens after inspection");
        runChecked(ride, true, 1);
        check(toilet.use(ALICE), "An open toilet is usable");
        INSPECTOR.performInspection(toilet);
        check(!toilet.isOpen() && !toilet.use(BOB), "Toilet cannot be used during inspection");
        INSPECTOR.completeInspection(toilet, "Cleaning and water supply passed inspection");
        check(toilet.isOpen() && toilet.use(BOB), "Toilet becomes usable after inspection");
        System.out.println("Ride inspection records: " + ride.getInspectionRecords());
        System.out.println("Toilet inspection records: " + toilet.getInspectionRecords());
    }

    /** Checks FIFO order, independent queues and empty-queue removal. */
    private static void part3Queues() {
        heading(3, "Independent FIFO queues and empty-queue handling");
        Ride ride = new Ride("R3", "Bumper Cars", 1);
        Show show = new Show("S3", "Magic Show", 1);
        for (Visitor v : List.of(ALICE, BOB, CAROL, DAVE)) {
            ride.enqueue(v);
        }
        show.enqueue(DAVE);
        System.out.println("Before removal: " + ride.getWaitingVisitors());
        check(ride.getWaitingVisitors().size() > ride.getCapacity(), "Round capacity does not limit queue length");
        check(ride.removeNextVisitor().equals(ALICE), "The earliest arrival is removed from the queue head");
        System.out.println("After removal: " + ride.getWaitingVisitors());
        check(ride.getWaitingVisitors().equals(List.of(BOB, CAROL, DAVE)), "Remaining visitors retain FIFO order");
        check(show.getWaitingVisitors().equals(List.of(DAVE)), "Queues of different facilities are independent");
        while (!ride.getWaitingVisitors().isEmpty()) {
            ride.removeNextVisitor();
        }
        check(ride.removeNextVisitor() == null, "Removing from an empty queue returns an explicit result without crashing");
    }

    /** Demonstrates explicit history entries, repeat visits, queries and sorted copies. */
    private static void part4History() {
        heading(4, "Service history, repeated visits, age sorting and two-field sorting");
        Park historyPark = new Park();
        Ride manualHistory = new Ride("R4-HISTORY", "Standalone History Demo", 2);
        historyPark.register(manualHistory);
        manualHistory.recordVisit(ALICE);
        manualHistory.recordVisit(CAROL);
        manualHistory.recordVisit(BOB);
        manualHistory.recordVisit(ALICE);
        manualHistory.printHistory();
        manualHistory.printHistoryByAge();
        manualHistory.printHistoryByNameAndTicket();
        check(manualHistory.hasServed(ALICE) && !manualHistory.hasServed(DAVE), "History queries demonstrate both served and unserved visitors");
        check(manualHistory.getServiceCount() == 4 && historyPark.getTotalServices() == 4 && historyPark.getDistinctVisitorCount() == 3, "Manual history entries update park totals and retain repeat visits");
        check(manualHistory.getWaitingVisitors().isEmpty() && manualHistory.getCompletedRounds() == 0, "Recording a completed visit does not invent queue entries or rounds");
        check(manualHistory.sortedHistory(null).equals(List.of(CAROL, ALICE, ALICE, BOB)), "Natural history sorting requires no comparator and retains repeats and same-age visitors");
        verifyTotals(historyPark);
        Ride ride = new Ride("R4", "Ferris Wheel", 5);
        ride.assignOperator(OPERATOR);
        for (Visitor v : List.of(ALICE, CAROL, BOB)) {
            ride.enqueue(v);
        }
        runChecked(ride, true, 3);
        System.out.println("The same visitor queues again after round one for round two:");
        ride.enqueue(ALICE);
        runChecked(ride, true, 1);
        List<Visitor> original = ride.getHistory();
        System.out.println("Complete original history: " + original);
        System.out.println("History copy sorted by age: " + ride.sortedHistory(Visitor.BY_AGE));
        List<Visitor> sorted = ride.sortedHistory(Visitor.BY_NAME_AND_TICKET);
        System.out.println("History copy sorted by name then ticket (natural string order): " + sorted);
        check(ride.getServiceCount() == 4 && original.stream().filter(ALICE::equals).count() == 2, "Repeat visits retain separate history records");
        check(ride.hasServed(new Visitor("2001", "Alias", 30, "Annual Pass")) && !ride.hasServed(DAVE), "History lookup identifies served and unserved visitors by ID");
        check(sorted.indexOf(BOB) < sorted.indexOf(ALICE), "Visitors with the same name are sorted by ticket: Discount before Standard");
        check(sorted.size() == original.size() && ride.getHistory().equals(original), "Sorting preserves all records and the original service order");
        check(ride.sortedHistory(Visitor.BY_AGE).size() == 4, "Age sorting retains same-age visitors and repeated records");
        check(ride.getCompletedRounds() == 2, "Repeat visits across rounds each retain a history record");
        for (Visitor visitor : original) {
            check(java.util.Collections.frequency(sorted, visitor) == java.util.Collections.frequency(original, visitor), "Two-field sorting preserves the record frequency for visitor " + visitor.getId() + " record frequency");
        }
    }

    /** Exercises capacity limits, missing operators, empty queues and inspection closure. */
    private static void part5Running() {
        heading(5, "Single-facility operation: capacity, operators, empty queues and inspections");
        Ride ride = new Ride("R5", "Roller Coaster", 2);
        Show show = new Show("S5", "Water Show", 2);
        for (Attraction a : List.of(ride, show)) {
            a.enqueue(ALICE);
            runChecked(a, false, 0);
            a.assignOperator(OPERATOR);
            runChecked(a, true, 1);
            runChecked(a, a instanceof Show, 0);
            for (Visitor v : List.of(ALICE, BOB, CAROL, DAVE)) {
                a.enqueue(v);
            }
            runChecked(a, true, 2);
            check(a.getWaitingVisitors().equals(List.of(CAROL, DAVE)), "Two visitors beyond capacity retain their relative order");
            runChecked(a, true, 2);
            a.enqueue(ALICE);
            a.enqueue(BOB);
            runChecked(a, true, 2);
        }
        ride.enqueue(DAVE);
        INSPECTOR.performInspection(ride);
        runChecked(ride, false, 0);
        INSPECTOR.completeInspection(ride, "Inspection passed");
        runChecked(ride, true, 1);
    }

    /** Demonstrates registration, lookup and the difference between visits and unique visitors. */
    private static void part6Park() {
        heading(6, "Park registration, lookup, visits and unique visitors");
        Park park = new Park();
        Ride ride = new Ride("R6", "Sightseeing Train", 2);
        Show show = new Show("S6", "Parade", 2);
        check(park.register(ride) && park.register(show), "Different attraction types are registered");
        check(park.register(new Ride("R6-SECOND", "Second Ride", 3)) && park.register(new Show("S6-SECOND", "Second Show", 4)), "Multiple rides and shows are registered in one park");
        check(!park.register(new Show("R6", "Duplicate Facility", 9)), "Duplicate IDs are rejected without replacing the original facility");
        check(park.findAttraction("R6").orElseThrow() == ride, "The original facility is found by its unique ID");
        check(park.findAttraction("MISSING").isEmpty(), "Missing IDs produce an explicit result");
        ride.assignOperator(OPERATOR);
        show.assignOperator(OPERATOR);
        ride.enqueue(ALICE);
        runChecked(ride, true, 1);
        ride.enqueue(ALICE);
        runChecked(ride, true, 1);
        show.enqueue(new Visitor("2001", "Alex", 20, "Standard Ticket"));
        show.enqueue(BOB);
        runChecked(show, true, 2);
        ride.enqueue(CAROL);
        park.printStatistics();
        check(park.getTotalServices() == 4, "A rides twice and watches once; B watches once: four total visits");
        check(park.getDistinctVisitorCount() == 2, "Repeated and cross-facility visits yield two unique IDs; waiting-only visitors are excluded");
        verifyTotals(park);
    }

    /** Checks round-trip storage, continued operation and invalid-file recovery. */
    private static void part7Storage(Path directory) throws IOException {
        heading(7, "File storage and recovery: full state, continued operation and invalid records");
        Park original = new Park();
        Ride ride = new Ride("R7", "Saved Roller Coaster", 2);
        Show show = new Show("S7", "Saved Theater", 2);
        Ride idle = new Ride("R7-IDLE", "Unstaffed Ride", 1);
        Toilet toilet = new Toilet("T7", "Saved Toilet");
        original.register(ride);
        original.register(show);
        original.register(idle);
        original.register(toilet);
        ride.assignOperator(OPERATOR);
        show.assignOperator(INSPECTOR);
        ride.enqueue(ALICE);
        ride.enqueue(ALICE);
        runChecked(ride, true, 2);
        show.enqueue(BOB);
        runChecked(show, true, 1);
        for (Visitor v : List.of(CAROL, DAVE, ALICE)) {
            ride.enqueue(v);
        }
        show.enqueue(BOB);
        show.enqueue(CAROL);
        idle.enqueue(DAVE);
        INSPECTOR.performInspection(ride);
        INSPECTOR.completeInspection(ride, "First safety inspection passed");
        INSPECTOR.performInspection(ride);
        INSPECTOR.performInspection(toilet);
        Path saved = directory.resolve("park-save.txt");
        Path roundTrip = directory.resolve("park-roundtrip.txt");
        check(ParkStorage.save(original, saved), "Park saved successfully");
        ParkStorage.LoadResult loaded = ParkStorage.load(saved);
        check(loaded.fileRead() && loaded.diagnostics().isEmpty(), "A valid save loads into a new park without errors");
        Park restored = loaded.park();
        check(restored != original, "Loading creates a separate park object");
        check(ParkStorage.save(restored, roundTrip), "The restored park can be saved again");
        check(Arrays.equals(Files.readAllBytes(saved), Files.readAllBytes(roundTrip)), "Round-trip files match byte for byte: types, IDs, names, capacities, operators, rounds, queues, repeated histories and inspections");
        check(restored.getTotalServices() == original.getTotalServices() && restored.getDistinctVisitorCount() == original.getDistinctVisitorCount(), "Statistics match after loading");
        Ride restoredRide = (Ride) restored.findAttraction("R7").orElseThrow();
        Show restoredShow = (Show) restored.findAttraction("S7").orElseThrow();
        Attraction restoredIdle = restored.findAttraction("R7-IDLE").orElseThrow();
        Toilet restoredToilet = restored.findToilet("T7").orElseThrow();
        check(restoredRide != ride && restoredRide.getOperator() != OPERATOR, "Facilities and employees are reconstructed from the file");
        check(!restoredRide.isOpen() && !restoredToilet.isOpen(), "An active inspection restores the closed state");
        runChecked(restoredRide, false, 0);
        check(!restoredToilet.use(ALICE), "The restored toilet still enforces its closed state");
        runChecked(restoredIdle, false, 0);
        INSPECTOR.completeInspection(restoredRide, "Inspection completed after loading");
        INSPECTOR.completeInspection(restoredToilet, "Cleaning completed after loading");
        check(restoredToilet.use(ALICE), "The restored toilet can finish inspection and reopen");
        runChecked(restoredRide, true, 2);
        restoredRide.enqueue(BOB);
        runChecked(restoredShow, true, 2);
        runChecked(restoredShow, true, 0);
        restoredIdle.assignOperator(OPERATOR);
        runChecked(restoredIdle, true, 1);
        verifyTotals(restored);
        Path continued = directory.resolve("park-continued.txt");
        check(ParkStorage.save(restored, continued), "The park can be saved after further queuing and operation");
        System.out.println("Applying the same operations to the original park for comparison:");
        runChecked(ride, false, 0);
        check(!toilet.use(ALICE), "Original and restored toilets have the same closed behavior");
        runChecked(idle, false, 0);
        INSPECTOR.completeInspection(ride, "Inspection completed after loading");
        INSPECTOR.completeInspection(toilet, "Cleaning completed after loading");
        check(toilet.use(ALICE), "Original and restored toilets have the same reopening behavior");
        runChecked(ride, true, 2);
        ride.enqueue(BOB);
        runChecked(show, true, 2);
        runChecked(show, true, 0);
        idle.assignOperator(OPERATOR);
        runChecked(idle, true, 1);
        Path originalContinued = directory.resolve("park-original-continued.txt");
        check(ParkStorage.save(original, originalContinued), "Original park saved after the same follow-up operations");
        check(Arrays.equals(Files.readAllBytes(continued), Files.readAllBytes(originalContinued)), "Original and restored parks remain byte-identical after the same operations");
        check(original.getTotalServices() == restored.getTotalServices() && original.getDistinctVisitorCount() == restored.getDistinctVisitorCount(), "Identical follow-up operations give matching visit and unique visitor totals");
        Path missing = directory.resolve("missing-subdirectory").resolve("absent.txt");
        check(!ParkStorage.load(missing).fileRead(), "A missing file does not crash the program");
        check(!ParkStorage.load(directory).fileRead(), "Unreadable file paths produce a clear error");
        check(!ParkStorage.save(original, directory), "Writing to a directory reports a clear error");
        Path damaged = directory.resolve("park-damaged.txt");
        List<String> badLines = new ArrayList<>(Files.readAllLines(saved, StandardCharsets.UTF_8));
        badLines.add("Q\t%%%INVALID_BASE64%%%");
        badLines.add(ParkStorage.encode("Q", "R7"));
        badLines.add(ParkStorage.encode("H", "R7", "2999", "Invalid Age", "abc", "Standard Ticket"));
        badLines.add(ParkStorage.encode("Q", "NO-SUCH-FACILITY", "2999", "Orphan Visitor", "20", "Standard Ticket"));
        badLines.add(ParkStorage.encode("A", "Ride", "BAD-CAPACITY", "Invalid Capacity", "0", "0"));
        badLines.add(ParkStorage.encode("A", "Ride", "BAD-ROUNDS", "Invalid Rounds", "2", "-1"));
        badLines.add(ParkStorage.encode("A", "Show", "R7", "Duplicate ID", "2", "0"));
        badLines.add(ParkStorage.encode("UNKNOWN", "Unknown Record"));
        Files.write(damaged, badLines, StandardCharsets.UTF_8);
        ParkStorage.LoadResult partial = ParkStorage.load(damaged);
        check(partial.fileRead() && partial.diagnostics().size() == 8, "Eight invalid records are reported and skipped individually");
        Path recovered = directory.resolve("park-recovered.txt");
        check(ParkStorage.save(partial.park(), recovered), "A partially recovered park can still be saved");
        check(Arrays.equals(Files.readAllBytes(saved), Files.readAllBytes(recovered)), "All valid data is retained after invalid records are skipped");
        Path badHeader = directory.resolve("park-bad-header.txt");
        Files.writeString(badHeader, "NOT A PARK FILE", StandardCharsets.UTF_8);
        check(!ParkStorage.load(badHeader).fileRead(), "Unsupported file formats are rejected");
    }

    /** Runs four facilities together and checks totals after every worker finishes. */
    private static void part8Concurrency() throws Exception {
        heading(8, "Concurrent facilities and shared statistics");
        Park park = new Park();
        Ride ride = new Ride("R8", "Concurrent Roller Coaster", 3);
        Show show = new Show("S8", "Concurrent Theater", 2);
        Show emptyShow = new Show("S8-EMPTY", "Empty Theater", 2);
        Ride rejectedRide = new Ride("R8-NO-OP", "Unstaffed Attraction", 2);
        for (Attraction a : List.of(ride, show, emptyShow, rejectedRide)) {
            park.register(a);
        }
        ride.assignOperator(OPERATOR);
        show.assignOperator(INSPECTOR);
        emptyShow.assignOperator(OPERATOR);
        for (Visitor v : List.of(ALICE, BOB, CAROL, DAVE)) {
            ride.enqueue(v);
        }
        for (Visitor v : List.of(ALICE, BOB, DAVE)) {
            show.enqueue(v);
        }
        rejectedRide.enqueue(DAVE);
        System.out.println("Total before concurrent operation=" + park.getTotalServices() + "; expected 3 + 2 + 0 + 0 = 5 visits");
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch ready = new CountDownLatch(4);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Attraction.RunResult>> tasks = new ArrayList<>();
        List<Attraction> facilities = List.of(ride, show, emptyShow, rejectedRide);
        try {
            for (Attraction a : facilities) {
                tasks.add(pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting for the concurrent start signal");
                    }
                    System.out.println(Thread.currentThread().getName() + " started running " + a.getId());
                    return a.runOneRound();
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Worker threads were not ready");
            }
            start.countDown();
            int served = 0;
            for (Future<Attraction.RunResult> task : tasks) {
                served += task.get(10, TimeUnit.SECONDS).served().size();
            }
            check(served == 5 && park.getTotalServices() == 5, "After all tasks finish, the shared atomic total has increased by five");
            check(ride.getHistory().equals(List.of(ALICE, BOB, CAROL)) && show.getHistory().equals(List.of(ALICE, BOB)), "Concurrent facilities respect their own capacity and FIFO order");
            check(ride.getWaitingVisitors().equals(List.of(DAVE)) && show.getWaitingVisitors().equals(List.of(DAVE)), "Unserved visitors retain their order after concurrent operation");
            check(ride.getCompletedRounds() == 1 && show.getCompletedRounds() == 1 && emptyShow.getCompletedRounds() == 1 && rejectedRide.getCompletedRounds() == 0, "Successful and empty-show runs add one round; rejected runs add none");
            check(rejectedRide.getWaitingVisitors().equals(List.of(DAVE)) && rejectedRide.getHistory().isEmpty(), "Rejected concurrent operations leave queues and histories unchanged");
            check(emptyShow.getServiceCount() == 0, "An empty show does not add visits");
        } finally {
            start.countDown();
            pool.shutdown();
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                pool.shutdownNow();
                if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Thread pool did not terminate");
                }
            }
        }
        check(pool.isTerminated(), "Thread pool shut down successfully");
        facilities.forEach(Attraction::printState);
        park.printStatistics();
        verifyTotals(park);
    }

    /** Compares queue, history and round count before and after one operation. */
    private static void runChecked(Attraction a, boolean expectedSuccess, int expectedCount) {
        System.out.println("--- Before operation ---");
        a.printState();
        List<Visitor> queueBefore = a.getWaitingVisitors();
        List<Visitor> historyBefore = a.getHistory();
        long roundsBefore = a.getCompletedRounds();
        Attraction.RunResult result = a.runOneRound();
        System.out.println("--- After operation ---");
        a.printState();
        check(result.success() == expectedSuccess && result.served().size() == expectedCount, "Success or rejection and actual service count match expectations");
        check(expectedCount <= a.getCapacity(), "Visitors served in one round do not exceed capacity");
        check(queueBefore.size() - a.getWaitingVisitors().size() == expectedCount && a.getServiceCount() - historyBefore.size() == expectedCount, "Queue decrease = visitors served = history increase");
        check(a.getWaitingVisitors().equals(queueBefore.subList(expectedCount, queueBefore.size())), "Remaining queue order is unchanged");
        List<Visitor> expectedHistory = new ArrayList<>(historyBefore);
        expectedHistory.addAll(queueBefore.subList(0, expectedCount));
        check(a.getHistory().equals(expectedHistory) && result.served().equals(queueBefore.subList(0, expectedCount)), "FIFO service appends only the visitors actually served in this round");
        check(a.getCompletedRounds() == roundsBefore + (expectedSuccess ? 1 : 0), "A successful operation adds one round; rejection leaves rounds unchanged");
    }

    /** Checks that the shared visit count matches history and bounds the unique count. */
    private static void verifyTotals(Park park) {
        long historyTotal = park.getAttractions().stream().mapToLong(Attraction::getServiceCount).sum();
        check(park.getTotalServices() == historyTotal, "Shared park total matches all facility history records");
        check(park.getDistinctVisitorCount() <= park.getTotalServices(), "Unique visitor count does not exceed total visits");
    }

    private static void heading(int part, String title) {
        System.out.println("\n========== Part " + part + ": " + title + " ==========");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Check failed: " + message);
        }
        checks++;
        System.out.println("[PASS] " + message);
    }

    /** Confirms that an invalid operation throws a validation or state exception. */
    private static void expectInvalid(Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            System.out.println("Expected error: " + ex.getMessage());
            check(true, message);
            return;
        }
        throw new AssertionError("Invalid operation was not rejected: " + message);
    }
}
