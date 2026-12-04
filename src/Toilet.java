import java.util.List;
import java.util.Objects;

/** An inspectable toilet; use is refused while closed and does not count as attraction service. */
public final class Toilet implements Inspectable {

    private final String id;

    private final String name;

    private final InspectionState inspection;

    /**
     * Creates an open toilet ready for use or inspection.
     * @param id nonempty identifier; person IDs must contain digits only
     * @param name required name
     * @throws IllegalArgumentException if required information is invalid
     */
    public Toilet(String id, String name) {
        this.id = Person.requireText(id, "厕所 ID");
        this.name = Person.requireText(name, "厕所名称");
        inspection = new InspectionState(id);
    }

    /** @return unchanged identifier */
    public String getId() { return id; }

    /** @return name */
    public String getName() { return name; }

    /**
     * Reports whether this visitor can use the toilet without changing park service totals.
     * @param visitor nonnull visitor
     * @return whether the toilet is open and usable
     */
    public synchronized boolean use(Visitor visitor) {
        Objects.requireNonNull(visitor, "游客不能为空");
        System.out.println(id + (isOpen() ? " 正常使用：" : " 检查关闭，拒绝使用：") + visitor);
        return isOpen();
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

    /** @return true when no inspection is active */
    @Override
    public synchronized boolean isOpen() { return inspection.isOpen(); }

    /** @return read-only inspection list copy */
    @Override
    public synchronized List<InspectionRecord> getInspectionRecords() { return inspection.snapshot(); }

    /** Restores an inspection record and the corresponding open or closed state. */
    synchronized void restoreInspection(Employee employee, boolean completed, String result) {
        inspection.restore(employee, completed, result);
    }

    /** @return readable details of this object */
    @Override
    public synchronized String toString() {
        return "Toilet{ID=" + id + ", 名称=" + name + ", 开放=" + isOpen() + "}";
    }
}
