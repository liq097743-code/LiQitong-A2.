import java.util.Objects;

/**
 * One inspection and its result; the employee is retained by reference.
 * @param targetId inspected object's identifier
 * @param inspector employee performing the inspection
 * @param completed whether the inspection is complete
 * @param result inspection result
 */
public record InspectionRecord(String targetId, Employee inspector, boolean completed, String result) {

    /**
     * Validates the inspection fields and marks unfinished records as in progress.
     * @param targetId inspected object's identifier
     * @param inspector employee performing the inspection
     * @param completed whether the inspection is complete
     * @param result inspection result
     */
    public InspectionRecord {
        targetId = Person.requireText(targetId, "Inspection target ID");
        Objects.requireNonNull(inspector, "Inspector must not be null");
        result = completed ? Person.requireText(result, "Inspection result") : "In progress";
    }

    /**
     * Returns readable details of this object.
     * @return readable details of this object
     */
    @Override
    public String toString() {
        return "Inspection{target=" + targetId + ", inspector=" + inspector + ", completed=" + completed + ", result=" + result + "}";
    }
}
