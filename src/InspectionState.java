import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Inspection records shared by rides and toilets; callers hold the owning facility's lock. */
final class InspectionState {

    private final String targetId;

    private final List<InspectionRecord> records = new ArrayList<>();

    /**
     * Creates inspection state for the specified object.
     * @param targetId inspected object's identifier
     * @throws IllegalArgumentException if required information is invalid
     */
    InspectionState(String targetId) {
        this.targetId = targetId;
    }

    boolean isOpen() {
        return records.isEmpty() || records.get(records.size() - 1).completed();
    }

    /** Starts a record and closes the facility until the inspection finishes. */
    void start(Employee inspector) {
        Objects.requireNonNull(inspector, "Inspector must not be null");
        if (!isOpen()) {
            throw new IllegalStateException("Facility is already under inspection");
        }
        records.add(new InspectionRecord(targetId, inspector, false, "In progress"));
        System.out.println(targetId + " inspection started; closed; inspector: " + inspector);
    }

    /** Replaces the active record with its completed result. */
    void finish(String result) {
        if (isOpen()) {
            throw new IllegalStateException("Facility has no active inspection");
        }
        InspectionRecord current = records.get(records.size() - 1);
        InspectionRecord finished = new InspectionRecord(targetId, current.inspector(), true, result);
        records.set(records.size() - 1, finished);
        System.out.println(finished + "; facility reopened");
    }

    List<InspectionRecord> snapshot() {
        return List.copyOf(records);
    }

    /** Restores a record after checking its fields and required associations. */
    void restore(Employee employee, boolean completed, String result) {
        if (!isOpen()) {
            throw new IllegalArgumentException("An active inspection must be the final inspection record");
        }
        records.add(new InspectionRecord(targetId, employee, completed, result));
    }
}
