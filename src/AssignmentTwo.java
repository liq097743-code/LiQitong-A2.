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

    private static final Employee OPERATOR = new Employee("1001", "孙静", 28, "游乐设施操作员");

    private static final Employee INSPECTOR = new Employee("1002", "李工", 36, "安全检查员");

    private static final Visitor ALICE = new Visitor("2001", "小林", 20, "普通票");

    private static final Visitor BOB = new Visitor("2002", "小林", 20, "优惠票");

    private static final Visitor CAROL = new Visitor("2003", "小陈", 16, "学生票");

    private static final Visitor DAVE = new Visitor("2004", "小周", 35, "普通票");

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
        System.out.println("\n========== 八部分演示完成：" + checks + " 项自动校验全部通过 ==========");
    }

    /** Demonstrates common details, validation, ID identity and natural visitor order. */
    private static void part1People() {
        heading(1, "员工与游客管理");
        System.out.println(OPERATOR);
        System.out.println(INSPECTOR);
        List<Visitor> people = new ArrayList<>(List.of(ALICE, BOB, CAROL, DAVE));
        people.forEach(System.out::println);
        java.util.Collections.sort(people);
        System.out.println("按年龄升序（同龄按 ID）：" + people);
        check(people.size() == 4 && people.get(0).equals(CAROL), "年龄排序正确且不丢失同龄游客");
        TreeSet<Visitor> ageSet = new TreeSet<>();
        ageSet.addAll(people);
        check(ageSet.size() == 4, "有序集合也保留同龄不同 ID 游客");
        Visitor sameId = new Visitor("2001", "另一个姓名", 25, "年票");
        System.out.println("相同 ID 的另一对象：" + sameId);
        check(ALICE.equals(sameId) && ALICE.hashCode() == sameId.hashCode(), "相同游客 ID 表示同一人");
        check(!ALICE.equals(BOB), "姓名相同而 ID 不同，仍是不同的人");
        check(new HashSet<>(List.of(ALICE, sameId, BOB)).size() == 2, "身份去重只按 ID");
        expectInvalid(() -> new Visitor("abc", "游客", 18, "普通票"), "拒绝非数字 ID");
        expectInvalid(() -> new Employee("1", " ", 18, "操作员"), "拒绝空姓名");
        expectInvalid(() -> new Visitor("1", "游客", 121, "普通票"), "拒绝不合理年龄");
        expectInvalid(() -> new Visitor("1", "游客", 18, ""), "拒绝空票种");
        expectInvalid(() -> new Employee("1", "员工", 18, ""), "拒绝空岗位");
        Visitor editable = new Visitor("0099", "修改前", 19, "普通票");
        editable.updateBasicInfo("修改后", 21);
        editable.setTicketType("年票");
        System.out.println("合法修改：" + editable);
        expectInvalid(() -> editable.updateBasicInfo("错误修改", -1), "修改信息也校验年龄");
        expectInvalid(() -> editable.updateBasicInfo(" ", 22), "修改信息也校验姓名");
        expectInvalid(() -> editable.setTicketType(""), "修改票种也校验");
        check(editable.getName().equals("修改后") && editable.getAge() == 21 && editable.getTicketType().equals("年票"), "非法修改后原信息完整保留");
        Employee editableEmployee = new Employee("99", "员工甲", 22, "检票员");
        editableEmployee.setPosition("操作员");
        expectInvalid(() -> editableEmployee.setPosition(" "), "修改岗位也校验");
        System.out.println("员工岗位修改：" + editableEmployee);
    }

    /** Demonstrates facility types, operator changes and the inspection workflow. */
    private static void part2Facilities() {
        heading(2, "游乐设施、演出与厕所；操作员及检查生命周期");
        Ride ride = new Ride("R2", "旋转木马", 2);
        Show show = new Show("S2", "欢乐剧场", 3);
        Toilet toilet = new Toilet("T2", "东门厕所");
        System.out.println(ride);
        System.out.println(show);
        System.out.println(toilet);
        expectInvalid(() -> new Ride("BAD", "非法容量", 0), "Ride 拒绝零容量");
        expectInvalid(() -> new Show("BAD", "非法容量", -1), "Show 拒绝负容量");
        for (Attraction a : List.of(ride, show)) {
            a.assignOperator(OPERATOR);
            a.assignOperator(INSPECTOR);
            check(a.getOperator() == INSPECTOR, "操作员可替换");
            a.removeOperator();
            check(a.getOperator() == null, "操作员可移除");
            a.assignOperator(OPERATOR);
        }
        check(!Inspectable.class.isInstance(show), "Show 不支持检查");
        for (Inspectable target : List.<Inspectable>of(ride, toilet)) {
            INSPECTOR.performInspection(target);
            check(!target.isOpen(), "员工通过同一 Inspectable 接口关闭不同类型对象");
            INSPECTOR.completeInspection(target, "统一接口检查通过");
            check(target.isOpen() && target.getInspectionRecords().get(0).inspector() == INSPECTOR, "员工通过同一接口记录结果并恢复开放");
        }
        ride.enqueue(ALICE);
        check(ride.isOpen() && toilet.isOpen(), "Ride 与 Toilet 初始开放");
        INSPECTOR.performInspection(ride);
        check(!ride.isOpen(), "Ride 检查过程中可查询关闭状态");
        runChecked(ride, false, 0);
        expectInvalid(() -> OPERATOR.performInspection(ride), "拒绝重复开始检查");
        expectInvalid(() -> INSPECTOR.completeInspection(ride, " "), "空检查结果不能结束检查");
        check(!ride.isOpen(), "非法检查结果不改变关闭状态");
        INSPECTOR.completeInspection(ride, "安全装置正常，通过检查");
        check(ride.isOpen(), "Ride 检查完成后重新开放");
        runChecked(ride, true, 1);
        check(toilet.use(ALICE), "开放厕所可使用");
        INSPECTOR.performInspection(toilet);
        check(!toilet.isOpen() && !toilet.use(BOB), "厕所检查关闭期间不能使用");
        INSPECTOR.completeInspection(toilet, "清洁和供水正常");
        check(toilet.isOpen() && toilet.use(BOB), "厕所检查结束恢复使用");
        System.out.println("Ride 检查记录：" + ride.getInspectionRecords());
        System.out.println("Toilet 检查记录：" + toilet.getInspectionRecords());
    }

    /** Checks FIFO order, independent queues and empty-queue removal. */
    private static void part3Queues() {
        heading(3, "独立 FIFO 排队管理与空队列处理");
        Ride ride = new Ride("R3", "碰碰车", 1);
        Show show = new Show("S3", "魔术秀", 1);
        for (Visitor v : List.of(ALICE, BOB, CAROL, DAVE)) {
            ride.enqueue(v);
        }
        show.enqueue(DAVE);
        System.out.println("移除前：" + ride.getWaitingVisitors());
        check(ride.getWaitingVisitors().size() > ride.getCapacity(), "等待队列没有用每轮容量作为人数上限");
        check(ride.removeNextVisitor().equals(ALICE), "从队首取出最早到达的游客");
        System.out.println("移除后：" + ride.getWaitingVisitors());
        check(ride.getWaitingVisitors().equals(List.of(BOB, CAROL, DAVE)), "剩余游客保持 FIFO 顺序");
        check(show.getWaitingVisitors().equals(List.of(DAVE)), "不同设施队列互不影响");
        while (!ride.getWaitingVisitors().isEmpty()) {
            ride.removeNextVisitor();
        }
        check(ride.removeNextVisitor() == null, "空队列移除返回明确结果而不崩溃");
    }

    /** Demonstrates explicit history entries, repeat visits, queries and sorted copies. */
    private static void part4History() {
        heading(4, "服务历史、重复记录、年龄排序与双属性排序");
        Park historyPark = new Park();
        Ride manualHistory = new Ride("R4-HISTORY", "独立历史演示", 2);
        historyPark.register(manualHistory);
        manualHistory.recordVisit(ALICE);
        manualHistory.recordVisit(CAROL);
        manualHistory.recordVisit(BOB);
        manualHistory.recordVisit(ALICE);
        manualHistory.printHistory();
        manualHistory.printHistoryByAge();
        manualHistory.printHistoryByNameAndTicket();
        check(manualHistory.hasServed(ALICE) && !manualHistory.hasServed(DAVE), "独立历史接口明确展示已服务及未服务查询");
        check(manualHistory.getServiceCount() == 4 && historyPark.getTotalServices() == 4 && historyPark.getDistinctVisitorCount() == 3, "手动记录服务同步维护全园统计且保留重复人次");
        check(manualHistory.getWaitingVisitors().isEmpty() && manualHistory.getCompletedRounds() == 0, "单独记录已完成服务不伪造排队或运行轮次");
        check(manualHistory.sortedHistory(null).equals(List.of(CAROL, ALICE, ALICE, BOB)), "无需提供比较器即可按自然顺序排列历史，保留重复和同龄游客");
        verifyTotals(historyPark);
        Ride ride = new Ride("R4", "摩天轮", 5);
        ride.assignOperator(OPERATOR);
        for (Visitor v : List.of(ALICE, CAROL, BOB)) {
            ride.enqueue(v);
        }
        runChecked(ride, true, 3);
        System.out.println("同一游客完成第一轮后再次排队，参加第二轮：");
        ride.enqueue(ALICE);
        runChecked(ride, true, 1);
        List<Visitor> original = ride.getHistory();
        System.out.println("完整原始历史：" + original);
        System.out.println("年龄排序副本：" + ride.sortedHistory(Visitor.BY_AGE));
        List<Visitor> sorted = ride.sortedHistory(Visitor.BY_NAME_AND_TICKET);
        System.out.println("姓名→票种排序副本（字符串自然顺序）：" + sorted);
        check(ride.getServiceCount() == 4 && original.stream().filter(ALICE::equals).count() == 2, "同一游客多次服务保留多条历史");
        check(ride.hasServed(new Visitor("2001", "别名", 30, "年票")) && !ride.hasServed(DAVE), "历史查询按游客 ID 正确识别已服务/未服务");
        check(sorted.indexOf(BOB) < sorted.indexOf(ALICE), "同名游客按第二属性票种排序：优惠票在普通票之前");
        check(sorted.size() == original.size() && ride.getHistory().equals(original), "排序不丢记录且不改变原始服务顺序");
        check(ride.sortedHistory(Visitor.BY_AGE).size() == 4, "年龄排序保留同龄游客及重复记录");
        check(ride.getCompletedRounds() == 2, "同一游客跨轮重复服务，每次均保留历史");
        for (Visitor visitor : original) {
            check(java.util.Collections.frequency(sorted, visitor) == java.util.Collections.frequency(original, visitor), "双属性排序保持游客 " + visitor.getId() + " 的记录次数");
        }
    }

    /** Exercises capacity limits, missing operators, empty queues and inspection closure. */
    private static void part5Running() {
        heading(5, "单设施运行：容量、无操作员、空队列与检查关闭");
        Ride ride = new Ride("R5", "过山车", 2);
        Show show = new Show("S5", "水上演出", 2);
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
            check(a.getWaitingVisitors().equals(List.of(CAROL, DAVE)), "超容量时两名未轮到的游客保留原相对顺序");
            runChecked(a, true, 2);
            a.enqueue(ALICE);
            a.enqueue(BOB);
            runChecked(a, true, 2);
        }
        ride.enqueue(DAVE);
        INSPECTOR.performInspection(ride);
        runChecked(ride, false, 0);
        INSPECTOR.completeInspection(ride, "检查合格");
        runChecked(ride, true, 1);
    }

    /** Demonstrates registration, lookup and the difference between visits and unique visitors. */
    private static void part6Park() {
        heading(6, "全园注册、查找、服务人次与独立游客统计");
        Park park = new Park();
        Ride ride = new Ride("R6", "观光列车", 2);
        Show show = new Show("S6", "巡游表演", 2);
        check(park.register(ride) && park.register(show), "注册不同类型设施");
        check(park.register(new Ride("R6-SECOND", "第二台游乐设施", 3)) && park.register(new Show("S6-SECOND", "第二个演出", 4)), "同一公园注册多个 Ride 和多个 Show");
        check(!park.register(new Show("R6", "重复设施", 9)), "重复 ID 拒绝注册，不覆盖原设施");
        check(park.findAttraction("R6").orElseThrow() == ride, "按唯一 ID 找到原设施");
        check(park.findAttraction("MISSING").isEmpty(), "不存在的 ID 有明确结果");
        ride.assignOperator(OPERATOR);
        show.assignOperator(OPERATOR);
        ride.enqueue(ALICE);
        runChecked(ride, true, 1);
        ride.enqueue(ALICE);
        runChecked(ride, true, 1);
        show.enqueue(new Visitor("2001", "小林", 20, "普通票"));
        show.enqueue(BOB);
        runChecked(show, true, 2);
        ride.enqueue(CAROL);
        park.printStatistics();
        check(park.getTotalServices() == 4, "A 乘坐两次、观看一次，B 观看一次：全园服务人次为 4");
        check(park.getDistinctVisitorCount() == 2, "跨设施、重复参与按 ID 去重为 2；不统计仅排队游客");
        verifyTotals(park);
    }

    /** Checks round-trip storage, continued operation and invalid-file recovery. */
    private static void part7Storage(Path directory) throws IOException {
        heading(7, "文件保存与恢复：完整状态、继续运行和损坏记录容错");
        Park original = new Park();
        Ride ride = new Ride("R7", "存档过山车", 2);
        Show show = new Show("S7", "存档剧场", 2);
        Ride idle = new Ride("R7-IDLE", "无操作员设施", 1);
        Toilet toilet = new Toilet("T7", "存档厕所");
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
        INSPECTOR.completeInspection(ride, "第一轮安全检查通过");
        INSPECTOR.performInspection(ride);
        INSPECTOR.performInspection(toilet);
        Path saved = directory.resolve("park-save.txt");
        Path roundTrip = directory.resolve("park-roundtrip.txt");
        check(ParkStorage.save(original, saved), "公园保存成功");
        ParkStorage.LoadResult loaded = ParkStorage.load(saved);
        check(loaded.fileRead() && loaded.diagnostics().isEmpty(), "正常存档无错误恢复到新公园");
        Park restored = loaded.park();
        check(restored != original, "恢复得到独立的新公园对象");
        check(ParkStorage.save(restored, roundTrip), "恢复后能够再次保存");
        check(Arrays.equals(Files.readAllBytes(saved), Files.readAllBytes(roundTrip)), "往返文件逐字节一致：类型、ID、姓名、容量、操作员、轮数、排队顺序、重复历史及检查状态全部保留");
        check(restored.getTotalServices() == original.getTotalServices() && restored.getDistinctVisitorCount() == original.getDistinctVisitorCount(), "恢复后统计一致");
        Ride restoredRide = (Ride) restored.findAttraction("R7").orElseThrow();
        Show restoredShow = (Show) restored.findAttraction("S7").orElseThrow();
        Attraction restoredIdle = restored.findAttraction("R7-IDLE").orElseThrow();
        Toilet restoredToilet = restored.findToilet("T7").orElseThrow();
        check(restoredRide != ride && restoredRide.getOperator() != OPERATOR, "设施和员工由文件重新构造");
        check(!restoredRide.isOpen() && !restoredToilet.isOpen(), "恢复检查中的关闭状态");
        runChecked(restoredRide, false, 0);
        check(!restoredToilet.use(ALICE), "恢复后的厕所关闭规则仍有效");
        runChecked(restoredIdle, false, 0);
        INSPECTOR.completeInspection(restoredRide, "恢复后完成检查");
        INSPECTOR.completeInspection(restoredToilet, "恢复后清洁完成");
        check(restoredToilet.use(ALICE), "恢复后的厕所可结束检查并重新开放");
        runChecked(restoredRide, true, 2);
        restoredRide.enqueue(BOB);
        runChecked(restoredShow, true, 2);
        runChecked(restoredShow, true, 0);
        restoredIdle.assignOperator(OPERATOR);
        runChecked(restoredIdle, true, 1);
        verifyTotals(restored);
        Path continued = directory.resolve("park-continued.txt");
        check(ParkStorage.save(restored, continued), "继续排队、运行后可再次保存");
        System.out.println("原公园执行相同后续操作，比较恢复前后的行为：");
        runChecked(ride, false, 0);
        check(!toilet.use(ALICE), "原公园厕所与恢复后的关闭行为一致");
        runChecked(idle, false, 0);
        INSPECTOR.completeInspection(ride, "恢复后完成检查");
        INSPECTOR.completeInspection(toilet, "恢复后清洁完成");
        check(toilet.use(ALICE), "原公园厕所与恢复后的重新开放行为一致");
        runChecked(ride, true, 2);
        ride.enqueue(BOB);
        runChecked(show, true, 2);
        runChecked(show, true, 0);
        idle.assignOperator(OPERATOR);
        runChecked(idle, true, 1);
        Path originalContinued = directory.resolve("park-original-continued.txt");
        check(ParkStorage.save(original, originalContinued), "原公园相同后续操作后的状态保存成功");
        check(Arrays.equals(Files.readAllBytes(continued), Files.readAllBytes(originalContinued)), "原公园与恢复公园执行相同操作后，全部持久状态仍逐字节一致");
        check(original.getTotalServices() == restored.getTotalServices() && original.getDistinctVisitorCount() == restored.getDistinctVisitorCount(), "相同后续操作的服务人次与独立游客人数一致");
        Path missing = directory.resolve("missing-subdirectory").resolve("absent.txt");
        check(!ParkStorage.load(missing).fileRead(), "缺失文件不会使程序崩溃");
        check(!ParkStorage.load(directory).fileRead(), "不可读取的文件路径得到明确错误");
        check(!ParkStorage.save(original, directory), "目标为目录时写入失败得到明确错误");
        Path damaged = directory.resolve("park-damaged.txt");
        List<String> badLines = new ArrayList<>(Files.readAllLines(saved, StandardCharsets.UTF_8));
        badLines.add("Q\t%%%INVALID_BASE64%%%");
        badLines.add(ParkStorage.encode("Q", "R7"));
        badLines.add(ParkStorage.encode("H", "R7", "2999", "损坏年龄", "abc", "普通票"));
        badLines.add(ParkStorage.encode("Q", "NO-SUCH-FACILITY", "2999", "孤立游客", "20", "普通票"));
        badLines.add(ParkStorage.encode("A", "Ride", "BAD-CAPACITY", "错误容量", "0", "0"));
        badLines.add(ParkStorage.encode("A", "Ride", "BAD-ROUNDS", "错误轮数", "2", "-1"));
        badLines.add(ParkStorage.encode("A", "Show", "R7", "重复 ID", "2", "0"));
        badLines.add(ParkStorage.encode("UNKNOWN", "未知记录"));
        Files.write(damaged, badLines, StandardCharsets.UTF_8);
        ParkStorage.LoadResult partial = ParkStorage.load(damaged);
        check(partial.fileRead() && partial.diagnostics().size() == 8, "八种坏记录逐条报告并跳过");
        Path recovered = directory.resolve("park-recovered.txt");
        check(ParkStorage.save(partial.park(), recovered), "部分恢复仍然能够保存");
        check(Arrays.equals(Files.readAllBytes(saved), Files.readAllBytes(recovered)), "跳过坏记录后所有原有有效数据完整保留");
        Path badHeader = directory.resolve("park-bad-header.txt");
        Files.writeString(badHeader, "NOT A PARK FILE", StandardCharsets.UTF_8);
        check(!ParkStorage.load(badHeader).fileRead(), "不支持的文件格式明确拒绝");
    }

    /** Runs four facilities together and checks totals after every worker finishes. */
    private static void part8Concurrency() throws Exception {
        heading(8, "多设施并发运行与共享统计");
        Park park = new Park();
        Ride ride = new Ride("R8", "并发过山车", 3);
        Show show = new Show("S8", "并发剧场", 2);
        Show emptyShow = new Show("S8-EMPTY", "空场剧场", 2);
        Ride rejectedRide = new Ride("R8-NO-OP", "无操作员项目", 2);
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
        System.out.println("并发前统计=" + park.getTotalServices() + "；预期 3 + 2 + 0 + 0 = 5 人次");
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
                        throw new IllegalStateException("等待并发开始超时");
                    }
                    System.out.println(Thread.currentThread().getName() + " 开始运行 " + a.getId());
                    return a.runOneRound();
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("工作线程未准备就绪");
            }
            start.countDown();
            int served = 0;
            for (Future<Attraction.RunResult> task : tasks) {
                served += task.get(10, TimeUnit.SECONDS).served().size();
            }
            check(served == 5 && park.getTotalServices() == 5, "等待所有任务完成后，共享原子计数准确增加 5");
            check(ride.getHistory().equals(List.of(ALICE, BOB, CAROL)) && show.getHistory().equals(List.of(ALICE, BOB)), "并发设施分别遵守自己的容量和 FIFO");
            check(ride.getWaitingVisitors().equals(List.of(DAVE)) && show.getWaitingVisitors().equals(List.of(DAVE)), "并发后未轮到的游客保持原顺序");
            check(ride.getCompletedRounds() == 1 && show.getCompletedRounds() == 1 && emptyShow.getCompletedRounds() == 1 && rejectedRide.getCompletedRounds() == 0, "成功运行加一轮，空场演出加一轮，拒绝运行不加轮数");
            check(rejectedRide.getWaitingVisitors().equals(List.of(DAVE)) && rejectedRide.getHistory().isEmpty(), "并发拒绝运行不改变队列和历史");
            check(emptyShow.getServiceCount() == 0, "空场演出不虚增服务人次");
        } finally {
            start.countDown();
            pool.shutdown();
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                pool.shutdownNow();
                if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("线程池未关闭");
                }
            }
        }
        check(pool.isTerminated(), "线程池已正常关闭");
        facilities.forEach(Attraction::printState);
        park.printStatistics();
        verifyTotals(park);
    }

    /** Compares queue, history and round count before and after one operation. */
    private static void runChecked(Attraction a, boolean expectedSuccess, int expectedCount) {
        System.out.println("--- 运行前 ---");
        a.printState();
        List<Visitor> queueBefore = a.getWaitingVisitors();
        List<Visitor> historyBefore = a.getHistory();
        long roundsBefore = a.getCompletedRounds();
        Attraction.RunResult result = a.runOneRound();
        System.out.println("--- 运行后 ---");
        a.printState();
        check(result.success() == expectedSuccess && result.served().size() == expectedCount, "运行成功/拒绝状态与服务人数符合预期");
        check(expectedCount <= a.getCapacity(), "单轮服务人数不超过容量");
        check(queueBefore.size() - a.getWaitingVisitors().size() == expectedCount && a.getServiceCount() - historyBefore.size() == expectedCount, "队列减少人数 = 实际服务人数 = 历史增加记录数");
        check(a.getWaitingVisitors().equals(queueBefore.subList(expectedCount, queueBefore.size())), "剩余队列顺序保持一致");
        List<Visitor> expectedHistory = new ArrayList<>(historyBefore);
        expectedHistory.addAll(queueBefore.subList(0, expectedCount));
        check(a.getHistory().equals(expectedHistory) && result.served().equals(queueBefore.subList(0, expectedCount)), "按 FIFO 服务，历史只追加本轮实际服务游客");
        check(a.getCompletedRounds() == roundsBefore + (expectedSuccess ? 1 : 0), "成功只增加一轮，拒绝运行保持轮数不变");
    }

    /** Checks that the shared visit count matches history and bounds the unique count. */
    private static void verifyTotals(Park park) {
        long historyTotal = park.getAttractions().stream().mapToLong(Attraction::getServiceCount).sum();
        check(park.getTotalServices() == historyTotal, "全园共享统计与各设施实际历史记录总数一致");
        check(park.getDistinctVisitorCount() <= park.getTotalServices(), "全园独立游客人数不大于服务人次");
    }

    private static void heading(int part, String title) {
        System.out.println("\n========== 第 " + part + " 部分：" + title + " ==========");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("校验失败：" + message);
        }
        checks++;
        System.out.println("[校验通过] " + message);
    }

    /** Confirms that an invalid operation throws a validation or state exception. */
    private static void expectInvalid(Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            System.out.println("预期错误：" + ex.getMessage());
            check(true, message);
            return;
        }
        throw new AssertionError("未拒绝非法操作：" + message);
    }
}
