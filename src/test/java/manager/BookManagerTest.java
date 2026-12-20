package manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Date;
import model.Book;
import model.BookCategory;
import model.Librarian;
import model.Student;
import model.Teacher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * BookManager 数组管理、借还规则、排序、格式化与容量边界测试。
 */
class BookManagerTest {

    private static final long ONE_DAY_MILLIS = 24L * 60 * 60 * 1000;

    private static Book book(String id, BookCategory category) {
        return new Book(id, "测试图书" + id, "测试作者", "ISBN-" + id, category);
    }

    /** 构造管理器的示例图书加载提示不进入测试日志。 */
    private static BookManager newManager() {
        PrintStream original = System.out;
        try (PrintStream sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8)) {
            System.setOut(sink);
            return new BookManager();
        } finally {
            System.setOut(original);
        }
    }

    private static String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            action.run();
            capture.flush();
        } finally {
            System.setOut(original);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static Date addDays(Date base, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(base);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTime();
    }

    private static Date fixedDate(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, 10, 0, 0);
        return calendar.getTime();
    }

    @Test
    @DisplayName("构造时批量加载 9 本示例图书，容量固定为 100")
    void constructorLoadsNineSampleBooks() {
        BookManager manager = newManager();
        assertEquals(9, manager.getBookCount());
        assertEquals(100, manager.getMaxBooks());

        Book first = manager.findBookById("B001");
        assertNotNull(first);
        assertEquals("Java编程思想", first.getTitle());
        assertEquals("Bruce Eckel", first.getAuthor());
        assertEquals("978-7-111-21382-6", first.getISBN());
        assertEquals(BookCategory.TEXTBOOK, first.getCategory());
        assertTrue(first.isAvailable());

        Book last = manager.findBookById("B009");
        assertNotNull(last);
        assertEquals("昭通学院学报", last.getTitle());
        assertEquals(BookCategory.PERIODICAL, last.getCategory());
        for (int i = 1; i <= 9; i++) {
            assertNotNull(manager.findBookById(String.format("B%03d", i)));
        }
    }

    @Test
    @DisplayName("添加图书：拒绝 null 与重复编号，合法图书追加到末尾")
    void addBookRejectsNullAndDuplicate() {
        BookManager manager = newManager();
        assertFalse(manager.addBook(null));
        assertFalse(manager.addBook(book("B001", BookCategory.FICTION)));

        Book added = book("B100", BookCategory.FICTION);
        assertTrue(manager.addBook(added));
        assertEquals(10, manager.getBookCount());
        assertTrue(added == manager.findBookById("B100"));
        assertFalse(manager.addBook(book("B100", BookCategory.TEXTBOOK)));
        assertEquals(10, manager.getBookCount());
    }

    @Test
    @DisplayName("数组容量边界：满 100 本后拒绝新增，删除一本后释放一个位置")
    void arrayCapacityIsOneHundredAndDeleteFreesSlot() {
        BookManager manager = newManager();
        for (int i = 10; i <= 100; i++) {
            assertTrue(manager.addBook(book(String.format("B%03d", i), BookCategory.TEXTBOOK)),
                    "第 " + i + " 本应添加成功");
        }
        assertEquals(100, manager.getBookCount());
        assertFalse(manager.addBook(book("B101", BookCategory.TEXTBOOK)));
        assertEquals(100, manager.getBookCount());

        assertTrue(manager.deleteBook("B050"));
        assertEquals(99, manager.getBookCount());
        assertNull(manager.findBookById("B050"));
        assertTrue(manager.addBook(book("B101", BookCategory.TEXTBOOK)));
        assertEquals(100, manager.getBookCount());
        assertNotNull(manager.findBookById("B101"));
    }

    @Test
    @DisplayName("删除图书：后续元素前移，编号为空或不存在返回 false")
    void deleteBookShiftsArrayAndHandlesMissing() {
        BookManager manager = newManager();
        assertFalse(manager.deleteBook(null));
        assertFalse(manager.deleteBook(""));
        assertFalse(manager.deleteBook("B999"));

        assertTrue(manager.deleteBook("B001"));
        assertEquals(8, manager.getBookCount());
        assertNull(manager.findBookById("B001"));
        assertNotNull(manager.findBookById("B002"));
        assertNotNull(manager.findBookById("B009"));
        Book[] available = manager.getAvailableBooks();
        assertEquals(8, available.length);
        assertEquals("B002", available[0].getId());
        assertFalse(manager.deleteBook("B001"));
    }

    @Test
    @DisplayName("按编号查找：不存在或 null 返回 null")
    void findBookByIdHandlesNullAndUnknown() {
        BookManager manager = newManager();
        assertNull(manager.findBookById(null));
        assertNull(manager.findBookById(""));
        assertNull(manager.findBookById("B999"));
        assertNotNull(manager.findBookById("B005"));
    }

    @Test
    @DisplayName("可借/已借数组随状态变化，返回副本不暴露内部数组")
    void availableAndBorrowedArraysReflectStateAndAreDefensiveCopies() {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        assertEquals(9, manager.getAvailableBooks().length);
        assertEquals(0, manager.getBorrowedBooks().length);

        assertTrue(manager.borrowBook("B001", student));
        Book[] available = manager.getAvailableBooks();
        Book[] borrowed = manager.getBorrowedBooks();
        assertEquals(8, available.length);
        assertEquals(1, borrowed.length);
        assertEquals("B001", borrowed[0].getId());
        assertEquals(9, available.length + borrowed.length);

        available[0] = null;
        borrowed[0] = null;
        assertNotNull(manager.findBookById("B002"));
        assertNotNull(manager.findBookById("B001"));
        assertEquals(8, manager.getAvailableBooks().length);
        assertEquals(1, manager.getBorrowedBooks().length);
    }

    @Test
    @DisplayName("借阅委托领域规则：学生可借教材，不能借参考书；教师可借参考书；管理员不可借")
    void borrowBookAppliesDomainRules() {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        Teacher teacher = new Teacher("T001", "张教授", "TEA001");
        Librarian librarian = new Librarian("L001", "管理员", "EMP001");

        assertFalse(manager.borrowBook(null, student));
        assertFalse(manager.borrowBook("B999", student));
        assertFalse(manager.borrowBook("B001", null));
        assertFalse(manager.borrowBook("B001", librarian));
        assertFalse(manager.borrowBook("B004", student), "学生不能借参考书");
        assertTrue(manager.findBookById("B004").isAvailable());

        assertTrue(manager.borrowBook("B001", student));
        Book textbook = manager.findBookById("B001");
        assertFalse(textbook.isAvailable());
        assertEquals("S001", textbook.getBorrowerId());
        assertEquals(1, student.getBorrowedCount());
        assertNotNull(textbook.getBorrowDate());
        assertNotNull(textbook.getDueDate());
        long days = (textbook.getDueDate().getTime() - textbook.getBorrowDate().getTime()) / ONE_DAY_MILLIS;
        assertTrue(days >= 59 && days <= 61, "学生借教材应为约 60 天，实际 " + days);
        assertFalse(manager.borrowBook("B001", teacher), "已借出的图书不能再次借阅");

        assertTrue(manager.borrowBook("B004", teacher));
        Book reference = manager.findBookById("B004");
        assertEquals("T001", reference.getBorrowerId());
        assertEquals(1, teacher.getBorrowedCount());
        long teacherDays = (reference.getDueDate().getTime() - reference.getBorrowDate().getTime()) / ONE_DAY_MILLIS;
        assertTrue(teacherDays >= 29 && teacherDays <= 31, "教师借参考书应为约 30 天，实际 " + teacherDays);
    }

    @Test
    @DisplayName("归还同步图书状态、借阅信息与用户数量；重复归还失败")
    void returnBookRestoresStateAndUserCount() {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        assertTrue(manager.borrowBook("B001", student));
        assertFalse(manager.returnBook(null));
        assertFalse(manager.returnBook("B999"));
        assertFalse(manager.returnBook("B002"), "在馆图书不能归还");

        assertTrue(manager.returnBook("B001"));
        Book book = manager.findBookById("B001");
        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
        assertNull(book.getBorrowDate());
        assertNull(book.getDueDate());
        assertEquals(0, student.getBorrowedCount());
        assertEquals(9, manager.getAvailableBooks().length);
        assertEquals(0, manager.getBorrowedBooks().length);
        assertFalse(manager.returnBook("B001"));
    }

    @Test
    @DisplayName("指定用户借阅列表按应还日期升序排列，无匹配或空编号返回空数组")
    void borrowedBooksByUserAreSortedByDueDateAscending() {
        BookManager manager = newManager();
        Student student = new Student("S900", "排序测试", "STU900");
        Date marchFirst = fixedDate(2026, 3, 1);
        Date marchTwentyFirst = addDays(marchFirst, 20);

        Book fiction = new Book("X001", "小说", "作者", "ISBN-X001", BookCategory.FICTION);
        Book textbook = new Book("X002", "教材", "作者", "ISBN-X002", BookCategory.TEXTBOOK);
        Book periodical = new Book("X003", "期刊", "作者", "ISBN-X003", BookCategory.PERIODICAL);
        assertTrue(fiction.borrow(student, marchFirst));      // 应还 2026-03-31
        assertTrue(textbook.borrow(student, marchFirst));     // 应还 2026-04-30
        assertTrue(periodical.borrow(student, marchTwentyFirst)); // 应还 2026-04-20
        assertTrue(manager.addBook(textbook));
        assertTrue(manager.addBook(fiction));
        assertTrue(manager.addBook(periodical));

        Book[] sorted = manager.getBooksBorrowedByUser("S900");
        assertEquals(3, sorted.length);
        assertEquals("X001", sorted[0].getId());
        assertEquals("X003", sorted[1].getId());
        assertEquals("X002", sorted[2].getId());
        assertTrue(sorted[0].getDueDate().getTime() <= sorted[1].getDueDate().getTime());
        assertTrue(sorted[1].getDueDate().getTime() <= sorted[2].getDueDate().getTime());

        assertEquals(0, manager.getBooksBorrowedByUser("S999").length);
        assertEquals(0, manager.getBooksBorrowedByUser(null).length);
        assertEquals(3, manager.getBorrowedBooks().length);
        assertEquals(9, manager.getAvailableBooks().length);
    }

    @Test
    @DisplayName("displayAllBooks 输出格式化列表、状态、ISBN、书名与作者")
    void displayAllBooksFormatsInformation() {
        BookManager manager = newManager();
        String initial = capture(manager::displayAllBooks);
        assertTrue(initial.contains("=== 所有图书列表 ==="));
        assertTrue(initial.contains("共 9 本图书"));
        assertTrue(initial.contains("ID: B001"));
        assertTrue(initial.contains("可借"));
        assertTrue(initial.contains("ISBN: 978-7-111-21382-6"));
        assertTrue(initial.contains("《Java编程思想》"));
        assertTrue(initial.contains("Bruce Eckel"));

        Student student = new Student("S001", "王小明", "STU001");
        assertTrue(manager.borrowBook("B006", student));
        String afterBorrow = capture(manager::displayAllBooks);
        assertTrue(afterBorrow.contains("借出"));
        assertTrue(afterBorrow.contains("《三体》"));
        assertTrue(afterBorrow.contains("刘慈欣"));
    }

    @Test
    @DisplayName("displayStatistics 输出总量、可借、已借与剩余容量")
    void displayStatisticsCounts() {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        assertTrue(manager.borrowBook("B001", student));
        String output = capture(manager::displayStatistics);
        assertTrue(output.contains("=== 图书统计信息 ==="));
        assertTrue(output.contains("总图书数量: 9"));
        assertTrue(output.contains("可借阅图书: 8"));
        assertTrue(output.contains("已借出图书: 1"));
        assertTrue(output.contains("可用容量: 91"));
    }

    @Test
    @DisplayName("formatBookInfo 对 null 返回占位文字，正常图书包含关键字段")
    void formatBookInfoHandlesNull() {
        BookManager manager = newManager();
        assertEquals("（空记录）", manager.formatBookInfo(null));
        String formatted = manager.formatBookInfo(manager.findBookById("B002"));
        assertTrue(formatted.contains("B002"));
        assertTrue(formatted.contains("算法导论"));
        assertTrue(formatted.contains("Erich Gamma"));
        assertTrue(formatted.contains("978-7-111-07575-2"));
    }

    @Test
    @DisplayName("清空全部图书后显示与统计不越界，容量恢复为 100")
    void emptyManagerDisplayAndStatistics() {
        BookManager manager = newManager();
        for (int i = 1; i <= 9; i++) {
            assertTrue(manager.deleteBook(String.format("B%03d", i)));
        }
        assertEquals(0, manager.getBookCount());
        assertEquals(0, manager.getAvailableBooks().length);
        assertEquals(0, manager.getBorrowedBooks().length);

        String listOutput = capture(manager::displayAllBooks);
        assertTrue(listOutput.contains("当前没有图书"));
        String statsOutput = capture(manager::displayStatistics);
        assertTrue(statsOutput.contains("总图书数量: 0"));
        assertTrue(statsOutput.contains("可借阅图书: 0"));
        assertTrue(statsOutput.contains("已借出图书: 0"));
        assertTrue(statsOutput.contains("可用容量: 100"));
    }

    @Test
    @DisplayName("重复调用 initSampleBooks 不产生重复记录，并能补回被删除的示例书")
    void initSampleBooksIsIdempotentAndRestoresDeleted() {
        BookManager manager = newManager();
        assertTrue(manager.deleteBook("B001"));
        assertTrue(manager.deleteBook("B009"));
        assertEquals(7, manager.getBookCount());

        String output = capture(manager::initSampleBooks);
        assertTrue(output.contains("------批量添加一些示例图书------"));
        assertEquals(9, manager.getBookCount());
        assertNotNull(manager.findBookById("B001"));
        assertNotNull(manager.findBookById("B009"));

        capture(manager::initSampleBooks);
        assertEquals(9, manager.getBookCount(), "重复初始化不应追加重复编号");
    }
}
