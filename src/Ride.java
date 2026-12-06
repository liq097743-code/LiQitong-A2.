import java.util.List;

/** A ride requiring an operator, waiting visitors and an open inspection state. */
public final class Ride extends Attraction implements Inspectable {

    private final InspectionState inspection;

    /**
     * Creates an open ride with no assigned operator.
     * @param id facility identifier
     * @param name required name
     * @param capacity positive maximum visitors per round
     * @throws IllegalArgumentException if required information is invalid
     */
    public Ride(String id, String name, int capacity) {
        super(id, name, capacity);
        inspection = new InspectionState(id);
    }

    /**
     * Supplies the facility-specific condition; the shared run method checks the operator.
     * @return reason for refusing the round, or null if allowed
     */
    @Override
    protected String rejectionReason() {
        if (!isOpen()) {
            return "Closed for inspection";
        }
        return getWaitingVisitors().isEmpty() ? "Waiting queue is empty" : null;
    }

    /**
     * Closes the object and starts a record; an active inspection cannot be started again.
     * @param employee employee associated with the operation
     */
    @Override
    public synchronized void startInspection(Employee employee) {
        inspection.start(employee);
    }

    /**
     * Requires a result, completes the active record and reopens the object.
     * @param result inspection result
     */
    @Override
    public synchronized void finishInspection(String result) {
        inspection.finish(result);
    }

    /**
     * Returns true when no inspection is active.
     * @return true when no inspection is active
     */
    @Override
    public synchronized boolean isOpen() { return inspection.isOpen(); }

    /**
     * Returns read-only inspection list copy.
     * @return read-only inspection list copy
     */
    @Override
    public synchronized List<InspectionRecord> getInspectionRecords() { return inspection.snapshot(); }

    /** Restores an inspection record and the corresponding open or closed state. */
    synchronized void restoreInspection(Employee employee, boolean completed, String result) {
        inspection.restore(employee, completed, result);
    }
}
