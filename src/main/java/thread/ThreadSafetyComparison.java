package thread;

import java.util.stream.Collectors;
import java.util.stream.Stream;
import model.Book;
import model.BookCategory;
import model.Student;
import model.User;

/**
 * 阶段5独立运行入口：对比线程不安全与线程安全的并发借阅。
 *
 * <p>两组测试都让 3 个线程同时借阅同一本新图书。第一组使用故意保留竞态窗口的
 * {@link BorrowThread}，第二组使用以共享图书为锁对象的 {@link SafeBorrowThread}。
 * 第一组全部线程 join 完成后才启动第二组，并在两组之间预留 1 秒间隔。</p>
 */
public class ThreadSafetyComparison {

    /** 每组并发借阅的线程数量。 */
    private static final int THREAD_COUNT = 3;

    /** 两组测试之间的等待时间（毫秒）。 */
    private static final long GROUP_PAUSE_MILLIS = 1000L;

    /**
     * 独立运行入口：依次执行不安全借阅测试、安全借阅测试并输出对比结论。
     */
    public static void main(String[] args) {
        System.out.println("=== 线程安全性对比测试 ===\n");

        System.out.println("【测试1: 存在线程安全问题的借阅】");
        testUnsafeBorrow();

        pauseBetweenGroups();

        System.out.println("\n【测试2: 使用synchronized的线程安全借阅】");
        testSafeBorrow();

        System.out.println("\n=== 对比结论 ===");
        System.out.println("不安全实现把“检查可借”和“修改状态”分开，多个线程可能同时借阅成功，"
                + "导致同一本图书被多人占用，借阅记录与图书状态不一致。");
        System.out.println("安全实现使用 synchronized(book) 保护共享图书，把检查与修改合并为原子操作，"
                + "因此只有一个线程借阅成功，其余线程均失败。");
    }

    /**
     * 测试1：3 个线程使用 {@link BorrowThread} 同时借阅同一本图书，展示“多人同时借阅成功”。
     */
    private static void testUnsafeBorrow() {
        Book book = createDemoBook("DEMO-UNSAFE-001", "并发借阅演示图书（不安全）");
        User[] users = createStudents("U");
        Thread[] threads = new Thread[THREAD_COUNT];
        for (int i = 0; i < THREAD_COUNT; i++) {
            threads[i] = new BorrowThread("不安全线程-" + (i + 1), book, users[i]);
        }
        startAndJoin(threads);

        int successCount = countSuccessfulUsers(users);
        System.out.println("--- 不安全测试结果 ---");
        System.out.println("借阅成功人数: " + successCount + "（同一本图书最多只能有 1 人借阅成功）");
        System.out.println("图书当前是否在馆: " + (book.isAvailable() ? "是" : "否"));
        System.out.println("各用户已借数量: " + formatBorrowedCounts(users));
        if (successCount > 1) {
            System.out.println("问题说明: 多个线程在修改状态前都判定图书“可借”，随后各自写入借阅成功，"
                    + "出现同一本图书被多人同时借阅成功的数据不一致现象。");
        } else {
            System.out.println("问题说明: 本次调度没有出现多个线程同时成功，但检查与修改分离仍然存在竞态窗口。");
        }
    }

    /**
     * 测试2：3 个线程使用 {@link SafeBorrowThread} 同时借阅同一本图书，验证只有一个线程成功。
     */
    private static void testSafeBorrow() {
        Book book = createDemoBook("DEMO-SAFE-001", "并发借阅演示图书（安全）");
        User[] users = createStudents("S");
        Thread[] threads = new Thread[THREAD_COUNT];
        for (int i = 0; i < THREAD_COUNT; i++) {
            threads[i] = new SafeBorrowThread("安全线程-" + (i + 1), book, users[i]);
        }
        startAndJoin(threads);

        int successCount = countSuccessfulUsers(users);
        System.out.println("--- 安全测试结果 ---");
        System.out.println("借阅成功人数: " + successCount + "（同一本图书最多只能有 1 人借阅成功）");
        System.out.println("图书当前是否在馆: " + (book.isAvailable() ? "是" : "否"));
        System.out.println("实际借阅者: " + (book.getBorrowerId() == null ? "无" : book.getBorrowerId()));
        System.out.println("各用户已借数量: " + formatBorrowedCounts(users));
        if (successCount == 1) {
            System.out.println("解决方案说明: synchronized(book) 将状态检查与状态修改保护在同一临界区中，"
                    + "同一时刻只有一个线程能进入，因此只有一人借阅成功。");
        } else {
            System.out.println("解决方案说明: 预期恰好 1 人成功，本次运行结果异常，请检查同步逻辑。");
        }
    }

    private static Book createDemoBook(String id, String title) {
        return new Book(id, title, "课程设计演示", "DEMO-" + id, BookCategory.TEXTBOOK);
    }

    private static User[] createStudents(String prefix) {
        return new User[]{
            new Student(prefix + "-S1", prefix + "学生1", prefix + "2026001"),
            new Student(prefix + "-S2", prefix + "学生2", prefix + "2026002"),
            new Student(prefix + "-S3", prefix + "学生3", prefix + "2026003")
        };
    }

    private static void startAndJoin(Thread[] threads) {
        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("测试线程等待被中断，结果可能不完整。");
                return;
            }
        }
    }

    private static int countSuccessfulUsers(User[] users) {
        int count = 0;
        for (User user : users) {
            if (user.getBorrowedCount() > 0) {
                count++;
            }
        }
        return count;
    }

    private static String formatBorrowedCounts(User[] users) {
        return Stream.of(users)
                .map(user -> user.getId() + "=" + user.getBorrowedCount())
                .collect(Collectors.joining(", "));
    }

    private static void pauseBetweenGroups() {
        try {
            Thread.sleep(GROUP_PAUSE_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("两组测试之间的等待被中断。");
        }
    }
}
