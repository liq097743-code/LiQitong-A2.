import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/** Shared queue, service history and operating rules for rides and shows. Each instance protects its own state with a lock. */
public abstract class Attraction {

    private final String id;

    private final String name;

    private final int capacity;

    private Employee operator;

    private final Deque<Visitor> waiting = new ArrayDeque<>();

    private final List<Visitor> history = new ArrayList<>();

    private long completedRounds;

    private Park owner;

    /**
     * Creates an attraction with a positive per-round capacity.
     * @param id facility identifier
     * @param name required name
     * @param capacity positive maximum visitors per round
     * @throws IllegalArgumentException if required information is invalid
     */
    protected Attraction(String id, String name, int capacity) {
        this.id = Person.requireText(id, "Facility ID");
        this.name = Person.requireText(name, "Facility name");
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be a positive integer");
        }
        this.capacity = capacity;
    }

    /**
     * Returns unchanged identifier.
     * @return unchanged identifier
     */
    public final String getId() { return id; }

    /**
     * Returns name.
     * @return name
     */
    public final String getName() { return name; }

    /**
     * Returns maximum visitors per round.
     * @return maximum visitors per round
     */
    public final int getCapacity() { return capacity; }

    /**
     * Returns current operator, or null when unassigned.
     * @return current operator, or null when unassigned
     */
    public synchronized Employee getOperator() { return operator; }

    /**
     * Returns successful rounds, including empty shows.
     * @return successful rounds, including empty shows
     */
    public synchronized long getCompletedRounds() { return completedRounds; }

    /**
     * Assigns or replaces the operator; null is not accepted.
     * @param employee employee associated with the operation
     */
    public synchronized void assignOperator(Employee employee) {
        operator = Objects.requireNonNull(employee, "Operator must not be null");
        System.out.println(id + " assigned/replaced operator: " + employee);
    }

    /** Removes the operator until another employee is assigned. */
    public synchronized void removeOperator() {
        System.out.println(id + " removed operator: " + operator);
        operator = null;
    }

    /**
     * Adds a visitor at the tail; round capacity does not limit queue length.
     * @param visitor nonnull visitor
     */
    public synchronized void enqueue(Visitor visitor) {
        waiting.addLast(Objects.requireNonNull(visitor, "Visitor must not be null"));
        System.out.println(id + " joined queue: " + visitor + "; queue size=" + waiting.size());
    }

    /**
     * Removes the queue head without recording a completed service.
     * @return removed visitor, or null when the queue is empty
     */
    public synchronized Visitor removeNextVisitor() {
        Visitor visitor = waiting.pollFirst();
        System.out.println(id + (visitor == null ? " queue is empty; nothing to remove" : " removed queue head: " + visitor));
        return visitor;
    }

    /**
     * Returns read-only FIFO list copy; visitor objects are shared.
     * @return read-only FIFO list copy; visitor objects are shared
     */
    public synchronized List<Visitor> getWaitingVisitors() { return List.copyOf(waiting); }

    /**
     * Returns read-only history copy including repeats; visitor objects are shared.
     * @return read-only history copy including repeats; visitor objects are shared
     */
    public synchronized List<Visitor> getHistory() { return List.copyOf(history); }

    /**
     * Records one completed visit and updates the park total. Repeats are kept; queue and round count are unchanged.
     * @param visitor nonnull visitor
     */
    public synchronized void recordVisit(Visitor visitor) {
        history.add(Objects.requireNonNull(visitor, "History visitor must not be null"));
        if (owner != null) {
            owner.recordServices(1);
        }
        System.out.println(id + " recorded completed visit: " + visitor + "; history visits=" + history.size());
    }

    /**
     * Returns service record count, including repeat visits.
     * @return service record count, including repeat visits
     */
    public synchronized int getServiceCount() {
        System.out.println(id + " historical visits=" + history.size());
        return history.size();
    }

    /**
     * Checks service history by visitor ID, not by object reference.
     * @param visitor nonnull visitor
     * @return whether the history contains the visitor ID
     */
    public synchronized boolean hasServed(Visitor visitor) {
        Objects.requireNonNull(visitor, "Lookup visitor must not be null");
        boolean found = history.contains(visitor);
        System.out.println(id + " visitor lookup ID=" + visitor.getId() + ", served before=" + found);
        return found;
    }

    /** Displays every service record in its original order, including repeats. */
    public synchronized void printHistory() {
        System.out.println(id + " complete service history (including repeats):");
        java.util.Iterator<Visitor> iterator = history.iterator();
        while (iterator.hasNext()) {
            System.out.println("  " + iterator.next());
        }
        System.out.println("History record count=" + history.size());
    }

    /** Displays a naturally sorted history copy without changing service order. */
    public synchronized void printHistoryByAge() {
        System.out.println(id + " history sorted by age: " + sortedHistory(null));
    }

    /** Displays history by name, then ticket type when names match. */
    public synchronized void printHistoryByNameAndTicket() {
        System.out.println(id + " history sorted by name and ticket: " + sortedHistory(Visitor.BY_NAME_AND_TICKET));
    }

    /**
     * Sorts a copy so duplicate records and original service order are preserved.
     * @param comparator sort order, or null for natural visitor order
     * @return read-only sorted copy with all repeat records preserved
     */
    public synchronized List<Visitor> sortedHistory(Comparator<Visitor> comparator) {
        List<Visitor> copy = new ArrayList<>(history);
        copy.sort(comparator);
        return List.copyOf(copy);
    }

    /**
     * Supplies the facility-specific condition; the shared run method checks the operator.
     * @return reason for refusing the round, or null if allowed
     */
    protected abstract String rejectionReason();

    /**
     * Checks conditions and serves the queue head up to capacity while holding the facility lock. Rejected runs change no business state.
     * @return success status, served visitors and operation message
     */
    public final synchronized RunResult runOneRound() {
        String reason = operator == null ? "No operator assigned" : rejectionReason();
        if (reason != null) {
            System.out.println(id + " run rejected: " + reason);
            return new RunResult(false, List.of(), reason);
        }
        List<Visitor> served = new ArrayList<>();
        while (served.size() < capacity && !waiting.isEmpty()) {
            served.add(waiting.removeFirst());
        }
        for (Visitor visitor : served) {
            recordVisit(visitor);
        }
        completedRounds++;
        System.out.println(id + " round " + completedRounds + " completed; served " + served.size() + "/" + capacity + " visitors; served visitors=" + served);
        return new RunResult(true, served, "Completed");
    }

    /** Associates this attraction with one park only. */
    synchronized void attachTo(Park park) {
        if (owner != null) {
            throw new IllegalArgumentException("Facility is already registered in a park");
        }
        owner = park;
    }

    /** Restores the round count and optional operator. */
    synchronized void restoreState(long rounds, Employee employee) {
        if (rounds < 0) {
            throw new IllegalArgumentException("Round count must not be negative");
        }
        completedRounds = rounds;
        operator = employee;
    }

    /** Restores one queue or history entry; history also updates the park total. */
    synchronized void restoreVisitor(Visitor visitor, boolean historical) {
        if (historical) {
            recordVisit(visitor);
        } else {
            waiting.addLast(visitor);
        }
    }

    /** Displays facility details, waiting visitors and service history. */
    public synchronized void printState() {
        System.out.println(this + "\n  queue=" + waiting + "\n  history=" + history);
    }

    /**
     * Returns readable details of this object.
     * @return readable details of this object
     */
    @Override
    public synchronized String toString() {
        return getClass().getSimpleName() + "{ID=" + id + ", name=" + name + ", capacity=" + capacity + ", operator=" + operator + ", completed rounds=" + completedRounds + ", visits=" + history.size() + "}";
    }

    /**
     * The outcome of one round, with a read-only copy of the served visitor list.
     * @param success whether the round completed
     * @param served visitors served during the round
     * @param message operation result
     */
    public record RunResult(boolean success, List<Visitor> served, String message) {

        /**
         * Copies the served list so callers cannot change its membership.
         * @param success whether the round completed
         * @param served visitors served during the round
         * @param message operation result
         */
        public RunResult {
            served = List.copyOf(served);
        }
    }
}
