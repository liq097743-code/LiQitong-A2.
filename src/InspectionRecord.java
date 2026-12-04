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
        targetId = Person.requireText(targetId, "检查对象 ID");
        Objects.requireNonNull(inspector, "检查员工不能为空");
        result = completed ? Person.requireText(result, "检查结果") : "检查中";
    }

    /** @return readable details of this object */
    @Override
    public String toString() {
        return "检查{对象=" + targetId + ", 执行人=" + inspector + ", 结束=" + completed + ", 结果=" + result + "}";
    }
}
