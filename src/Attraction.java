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
     * @param id nonempty identifier; person IDs must contain digits only
     * @param name required name
     * @param capacity positive maximum visitors per round
     * @throws IllegalArgumentException if required information is invalid
     */
    protected Attraction(String id, String name, int capacity) {
        this.id = Person.requireText(id, "设施 ID");
        this.name = Person.requireText(name, "设施名称");
        if (capacity <= 0) {
            throw new IllegalArgumentException("容量必须为正整数");
        }
        this.capacity = capacity;
    }

    /** @return unchanged identifier */
    public final String getId() { return id; }

    /** @return name */
    public final String getName() { return name; }

    /** @return maximum visitors per round */
    public final int getCapacity() { return capacity; }

    /** @return current operator, or null when unassigned */
    public synchronized Employee getOperator() { return operator; }

    /** @return successful rounds, including empty shows */
    public synchronized long getCompletedRounds() { return completedRounds; }

    /**
     * Assigns or replaces the operator; null is not accepted.
     * @param employee employee associated with the operation
     */
    public synchronized void assignOperator(Employee employee) {
        operator = Objects.requireNonNull(employee, "操作员不能为空");
        System.out.println(id + " 分配/替换操作员：" + employee);
    }

    /** Removes the operator until another employee is assigned. */
    public synchronized void removeOperator() {
        System.out.println(id + " 移除操作员：" + operator);
        operator = null;
    }

    /**
     * Adds a visitor at the tail; round capacity does not limit queue length.
     * @param visitor nonnull visitor
     */
    public synchronized void enqueue(Visitor visitor) {
        waiting.addLast(Objects.requireNonNull(visitor, "游客不能为空"));
        System.out.println(id + " 加入队尾：" + visitor + "；排队人数=" + waiting.size());
    }

    /**
     * Removes the queue head without recording a completed service.
     * @return removed visitor, or null when the queue is empty
     */
    public synchronized Visitor removeNextVisitor() {
        Visitor visitor = waiting.pollFirst();
        System.out.println(id + (visitor == null ? " 队列为空，无法移除" : " 移除队首：" + visitor));
        return visitor;
    }

    /** @return read-only FIFO list copy; visitor objects are shared */
    public synchronized List<Visitor> getWaitingVisitors() { return List.copyOf(waiting); }

    /** @return read-only history copy including repeats; visitor objects are shared */
    public synchronized List<Visitor> getHistory() { return List.copyOf(history); }

    /**
     * Records one completed visit and updates the park total. Repeats are kept; queue and round count are unchanged.
     * @param visitor nonnull visitor
     */
    public synchronized void recordVisit(Visitor visitor) {
        history.add(Objects.requireNonNull(visitor, "历史游客不能为空"));
        if (owner != null) {
            owner.recordServices(1);
        }
        System.out.println(id + " 记录已完成服务：" + visitor + "；历史人次=" + history.size());
    }

    /** @return service record count, including repeat visits */
    public synchronized int getServiceCount() {
        System.out.println(id + " 历史服务人次=" + history.size());
        return history.size();
    }

    /**
     * Checks service history by visitor ID, not by object reference.
     * @param visitor nonnull visitor
     * @return whether the history contains the visitor ID
     */
    public synchronized boolean hasServed(Visitor visitor) {
        Objects.requireNonNull(visitor, "查询游客不能为空");
        boolean found = history.contains(visitor);
        System.out.println(id + " 查询游客 ID=" + visitor.getId() + "，是否已服务=" + found);
        return found;
    }

    /** Displays every service record in its original order, including repeats. */
    public synchronized void printHistory() {
        System.out.println(id + " 完整服务历史（允许重复）：");
        java.util.Iterator<Visitor> iterator = history.iterator();
        while (iterator.hasNext()) {
            System.out.println("  " + iterator.next());
        }
        System.out.println("历史记录总数=" + history.size());
    }

    /** Displays a naturally sorted history copy without changing service order. */
    public synchronized void printHistoryByAge() {
        System.out.println(id + " 按年龄自然排序的历史：" + sortedHistory(null));
    }

    /** Displays history by name, then ticket type when names match. */
    public synchronized void printHistoryByNameAndTicket() {
        System.out.println(id + " 按姓名、票种排序的历史：" + sortedHistory(Visitor.BY_NAME_AND_TICKET));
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
        String reason = operator == null ? "没有操作员" : rejectionReason();
        if (reason != null) {
            System.out.println(id + " 拒绝运行：" + reason);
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
        System.out.println(id + " 第 " + completedRounds + " 轮完成，实际服务 " + served.size() + "/" + capacity + " 人；服务人员=" + served);
        return new RunResult(true, served, "完成");
    }

    /** Associates this attraction with one park only. */
    synchronized void attachTo(Park park) {
        if (owner != null) {
            throw new IllegalArgumentException("设施已经注册在公园中");
        }
        owner = park;
    }

    /** Restores the round count and optional operator. */
    synchronized void restoreState(long rounds, Employee employee) {
        if (rounds < 0) {
            throw new IllegalArgumentException("轮数不能为负数");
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
        System.out.println(this + "\n  队列=" + waiting + "\n  历史=" + history);
    }

    /** @return readable details of this object */
    @Override
    public synchronized String toString() {
        return getClass().getSimpleName() + "{ID=" + id + ", 名称=" + name + ", 容量=" + capacity + ", 操作员=" + operator + ", 已运行轮数=" + completedRounds + ", 服务人次=" + history.size() + "}";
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
