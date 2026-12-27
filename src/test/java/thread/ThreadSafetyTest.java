package thread;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Book;
import model.BookCategory;
import model.Student;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 阶段5多线程测试：验证线程类契约、不安全实现的竞态复现、安全实现“恰好一人成功”
 * 以及独立对比入口的输出。
 */
class ThreadSafetyTest {

    private static final long JOIN_TIMEOUT_MILLIS = 5000L;

    @Test
    @DisplayName("BorrowThread 与 SafeBorrowThread 继承 Thread 且构造签名符合指导书")
    void threadClassesMatchRequiredContract() throws Exception {
        assertTrue(Thread.class.isAssignableFrom(BorrowThread.class));
        assertTrue(Thread.class.isAssignableFrom(SafeBorrowThread.class));

        Constructor<BorrowThread> unsafe = BorrowThread.class.getDeclaredConstructor(String.class, Book.class, User.class);
        Constructor<SafeBorrowThread> safe = SafeBorrowThread.class.getDeclaredConstructor(String.class, Book.class, User.class);
        assertTrue(Modifier.isPublic(unsafe.getModifiers()));
        assertTrue(Modifier.isPublic(safe.getModifiers()));
        assertNotNull(BorrowThread.class.getDeclaredMethod("run"));
        assertNotNull(SafeBorrowThread.class.getDeclaredMethod("run"));
    }

    @Test
    @DisplayName("ThreadSafetyComparison 提供独立 main 入口并调用两组对比测试")
    void comparisonExposesIndependentMain() throws Exception {
        Method main = ThreadSafetyComparison.class.getDeclaredMethod("main", String[].class);
        assertTrue(Modifier.isPublic(main.getModifiers()));
        assertTrue(Modifier.isStatic(main.getModifiers()));
        assertEquals(void.class, main.getReturnType());
    }

    @Test
    @DisplayName("不安全借阅：三个线程同时判定可借，出现多人同时借阅成功")
    void unsafeBorrowReproducesLostUpdate() {
        Book book = demoBook("UNSAFE-BOOK");
        User[] users = students("U");
        Thread[] threads = new Thread[3];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new BorrowThread("不安全测试线程-" + (i + 1), book, users[i]);
        }

        String output = captureOutput(() -> startAndJoin(threads));
        int successCount = countBorrowedUsers(users);

        assertTrue(successCount >= 2,
                "应至少有两个线程借阅成功，实际成功人数=" + successCount + "\n" + output);
        assertFalse(book.isAvailable(), "不安全演示结束后图书状态应为已借出");
        assertTrue(output.contains("开始借阅《" + book.getTitle() + "》"));
        assertTrue(output.contains("借阅《" + book.getTitle() + "》成功！"));
        assertEquals(successCount, countOccurrences(output, "》成功！"),
                "每个成功线程都应输出成功信息\n" + output);
    }

    @Test
    @DisplayName("安全借阅：三个线程同时借同一本书，恰好一个成功且借阅记录完整")
    void safeBorrowAllowsExactlyOneWinner() {
        Book book = demoBook("SAFE-BOOK");
        User[] users = students("S");
        Thread[] threads = new Thread[3];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new SafeBorrowThread("安全测试线程-" + (i + 1), book, users[i]);
        }

        String output = captureOutput(() -> startAndJoin(threads));
        int successCount = countBorrowedUsers(users);

        assertEquals(1, successCount, "同步借阅只能有一个线程成功\n" + output);
        assertFalse(book.isAvailable());
        assertNotNull(book.getBorrowerId());
        assertNotNull(book.getBorrowDate());
        assertNotNull(book.getDueDate());
        assertEquals(1, users[0].getBorrowedCount() + users[1].getBorrowedCount() + users[2].getBorrowedCount());
        assertEquals(1, countOccurrences(output, "》成功！"), "只有成功线程输出成功信息\n" + output);
        assertEquals(2, countOccurrences(output, "》失败："), "其余两个线程应输出失败信息\n" + output);
    }

    @Test
    @DisplayName("图书已被借出时：不安全线程与安全线程均借阅失败且不修改状态")
    void bothThreadsRejectAlreadyBorrowedBook() throws Exception {
        Book unsafeBook = demoBook("UNSAFE-ALREADY-BORROWED");
        User unsafeOwner = new Student("OWNER-1", "原借阅人", "OWNER-001");
        User unsafeOther = new Student("OTHER-1", "其他学生", "OTHER-001");
        assertTrue(unsafeBook.borrow(unsafeOwner, new Date()));

        BorrowThread unsafe = new BorrowThread("不安全失败线程", unsafeBook, unsafeOther);
        String unsafeOutput = captureOutput(() -> startAndJoin(new Thread[]{unsafe}));
        assertEquals(0, unsafeOther.getBorrowedCount());
        assertEquals(unsafeOwner.getId(), unsafeBook.getBorrowerId());
        assertFalse(unsafeBook.isAvailable());
        assertTrue(unsafeOutput.contains("失败：图书已被借出。"), unsafeOutput);

        Book safeBook = demoBook("SAFE-ALREADY-BORROWED");
        User safeOwner = new Student("OWNER-2", "原借阅人", "OWNER-002");
        User safeOther = new Student("OTHER-2", "其他学生", "OTHER-002");
        assertTrue(safeBook.borrow(safeOwner, new Date()));

        SafeBorrowThread safe = new SafeBorrowThread("安全失败线程", safeBook, safeOther);
        String safeOutput = captureOutput(() -> startAndJoin(new Thread[]{safe}));
        assertEquals(0, safeOther.getBorrowedCount());
        assertEquals(safeOwner.getId(), safeBook.getBorrowerId());
        assertFalse(safeBook.isAvailable());
        assertTrue(safeOutput.contains("失败：图书已被借出或用户不满足借阅条件。"), safeOutput);
    }

    @Test
    @DisplayName("构造参数为空时两个线程类均拒绝创建")
    void constructorsRejectNullArguments() {
        Book book = demoBook("NULL-CHECK");
        User user = new Student("N-1", "空参测试", "N-001");
        assertThrows(NullPointerException.class, () -> new BorrowThread("t", null, user));
        assertThrows(NullPointerException.class, () -> new BorrowThread("t", book, null));
        assertThrows(NullPointerException.class, () -> new SafeBorrowThread("t", null, user));
        assertThrows(NullPointerException.class, () -> new SafeBorrowThread("t", book, null));
    }

    @Test
    @DisplayName("独立对比入口输出两组测试、问题说明、解决方案说明与对比结论")
    void comparisonMainPrintsBothScenariosAndConclusions() {
        String output = captureOutput(() -> ThreadSafetyComparison.main(new String[0]));

        assertTrue(output.contains("=== 线程安全性对比测试 ==="), output);
        assertTrue(output.contains("【测试1: 存在线程安全问题的借阅】"), output);
        assertTrue(output.contains("【测试2: 使用synchronized的线程安全借阅】"), output);
        assertTrue(output.contains("问题说明:"), output);
        assertTrue(output.contains("解决方案说明:"), output);
        assertTrue(output.contains("=== 对比结论 ==="), output);
        assertTrue(output.contains("synchronized(book)"), output);

        Matcher counts = Pattern.compile("借阅成功人数: (\\d+)").matcher(output);
        assertTrue(counts.find(), "应输出不安全测试的成功人数\n" + output);
        int unsafeSuccess = Integer.parseInt(counts.group(1));
        assertTrue(counts.find(), "应输出安全测试的成功人数\n" + output);
        int safeSuccess = Integer.parseInt(counts.group(1));
        assertTrue(unsafeSuccess >= 2, "不安全测试应出现多人成功，实际=" + unsafeSuccess + "\n" + output);
        assertEquals(1, safeSuccess, "安全测试应恰好一人成功\n" + output);
    }

    private static Book demoBook(String id) {
        return new Book(id, "并发测试图书-" + id, "课程设计演示", "DEMO-" + id, BookCategory.TEXTBOOK);
    }

    private static User[] students(String prefix) {
        return new User[]{
            new Student(prefix + "-1", prefix + "学生1", prefix + "-2026001"),
            new Student(prefix + "-2", prefix + "学生2", prefix + "-2026002"),
            new Student(prefix + "-3", prefix + "学生3", prefix + "-2026003")
        };
    }

    private static int countBorrowedUsers(User[] users) {
        int count = 0;
        for (User user : users) {
            if (user.getBorrowedCount() > 0) {
                count++;
            }
        }
        return count;
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    private static void startAndJoin(Thread[] threads) {
        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            try {
                thread.join(JOIN_TIMEOUT_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError("等待测试线程时被中断", e);
            }
            if (thread.isAlive()) {
                thread.interrupt();
                throw new AssertionError("测试线程未在超时时间内结束: " + thread.getName());
            }
        }
    }

    private static String captureOutput(Runnable action) {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            action.run();
            capture.flush();
        } finally {
            System.setOut(originalOut);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
