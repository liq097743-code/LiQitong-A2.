import java.util.List;

/** Common inspection operations for objects that close during an inspection. */
public interface Inspectable {

    /**
     * Closes the object and starts a record; an active inspection cannot be started again.
     * @param inspector employee performing the inspection
     */
    void startInspection(Employee inspector);

    /**
     * Requires a result, completes the active record and reopens the object.
     * @param result inspection result
     */
    void finishInspection(String result);

    /**
     * Returns true when no inspection is active.
     * @return true when no inspection is active
     */
    boolean isOpen();

    /**
     * Returns read-only inspection list copy.
     * @return read-only inspection list copy
     */
    List<InspectionRecord> getInspectionRecords();
}
