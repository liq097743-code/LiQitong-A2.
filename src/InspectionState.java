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
        Objects.requireNonNull(inspector, "检查员工不能为空");
        if (!isOpen()) {
            throw new IllegalStateException("设施已经在检查中");
        }
        records.add(new InspectionRecord(targetId, inspector, false, "检查中"));
        System.out.println(targetId + " 开始检查，已关闭；执行人：" + inspector);
    }

    /** Replaces the active record with its completed result. */
    void finish(String result) {
        if (isOpen()) {
            throw new IllegalStateException("设施当前没有进行检查");
        }
        InspectionRecord current = records.get(records.size() - 1);
        InspectionRecord finished = new InspectionRecord(targetId, current.inspector(), true, result);
        records.set(records.size() - 1, finished);
        System.out.println(finished + "；设施重新开放");
    }

    List<InspectionRecord> snapshot() {
        return List.copyOf(records);
    }

    /** Restores a record after checking its fields and required associations. */
    void restore(Employee employee, boolean completed, String result) {
        if (!isOpen()) {
            throw new IllegalArgumentException("进行中的检查必须是最后一条检查记录");
        }
        records.add(new InspectionRecord(targetId, employee, completed, result));
    }
}
