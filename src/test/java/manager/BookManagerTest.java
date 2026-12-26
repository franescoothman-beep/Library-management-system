package manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import exception.BookNotAvailableException;
import exception.BookNotFoundException;
import exception.BorrowLimitExceededException;
import exception.LibraryException;
import model.Book;
import model.BookCategory;
import model.Librarian;
import model.Student;
import model.Teacher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import util.GenericContainer;

/**
 * BookManager 阶段3集合版测试：List/Map/GenericContainer 同步、Stream 查询排序、
 * 借还规则、格式化与无固定容量增长。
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

    @SuppressWarnings("unchecked")
    private static <T> T field(BookManager manager, String name) throws ReflectiveOperationException {
        Field field = BookManager.class.getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(manager);
    }

    private static void assertStructuresInSync(BookManager manager, int expectedSize) throws ReflectiveOperationException {
        List<Book> list = field(manager, "bookList");
        Map<String, Book> index = field(manager, "bookIdIndex");
        GenericContainer<Book> container = field(manager, "bookContainer");
        assertEquals(expectedSize, list.size(), "bookList 大小应同步");
        assertEquals(expectedSize, index.size(), "bookIdIndex 大小应同步");
        assertEquals(expectedSize, container.size(), "bookContainer 大小应同步");
        for (Book book : list) {
            assertSame(book, index.get(book.getId()), "索引应引用同一 Book 对象");
            assertTrue(container.getElements().stream().anyMatch(item -> item == book), "泛型容器应包含同一引用");
        }
    }

    @Test
    @DisplayName("构造时批量加载 9 本示例图书，List/Map/GenericContainer 三结构一致")
    void constructorLoadsNineSampleBooks() throws Exception {
        BookManager manager = newManager();
        assertEquals(9, manager.getBookCount());
        assertStructuresInSync(manager, 9);
        assertEquals(9, manager.getAvailableBooks().size());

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
    @DisplayName("添加图书：拒绝 null 与重复编号，合法图书追加并同步列表、索引和泛型容器")
    void addBookRejectsNullAndDuplicate() throws Exception {
        BookManager manager = newManager();
        LibraryException nullBook = assertThrows(LibraryException.class, () -> manager.addBook(null));
        assertEquals("图书不能为空", nullBook.getMessage());
        LibraryException duplicate = assertThrows(LibraryException.class,
                () -> manager.addBook(book("B001", BookCategory.FICTION)));
        assertTrue(duplicate.getMessage().contains("B001"));
        assertStructuresInSync(manager, 9);

        Book added = book("B100", BookCategory.FICTION);
        assertTrue(manager.addBook(added));
        assertEquals(10, manager.getBookCount());
        assertSame(added, manager.findBookById("B100"));
        List<Book> list = field(manager, "bookList");
        assertSame(added, list.get(list.size() - 1), "新书应追加到列表末尾");
        assertStructuresInSync(manager, 10);

        assertThrows(LibraryException.class, () -> manager.addBook(book("B100", BookCategory.TEXTBOOK)));
        assertEquals(10, manager.getBookCount());
        assertStructuresInSync(manager, 10);
    }

    @Test
    @DisplayName("集合无固定容量：可超过旧的 100 本上限，仍能查找与删除")
    void collectionsGrowBeyondOldFixedCapacity() throws Exception {
        BookManager manager = newManager();
        for (int i = 10; i <= 150; i++) {
            assertTrue(manager.addBook(book(String.format("B%03d", i), BookCategory.TEXTBOOK)),
                    "第 " + i + " 本应添加成功");
        }
        assertEquals(150, manager.getBookCount());
        assertStructuresInSync(manager, 150);
        assertNotNull(manager.findBookById("B150"));

        assertTrue(manager.deleteBook("B050"));
        assertEquals(149, manager.getBookCount());
        BookNotFoundException missing = assertThrows(BookNotFoundException.class,
                () -> manager.findBookById("B050"));
        assertTrue(missing.getMessage().contains("B050"));
        assertStructuresInSync(manager, 149);
        assertTrue(manager.addBook(book("B151", BookCategory.TEXTBOOK)));
        assertEquals(150, manager.getBookCount());
        assertStructuresInSync(manager, 150);
        assertNotNull(manager.findBookById("B151"));
    }

    @Test
    @DisplayName("删除图书：同步移除列表、索引、容器元素；借出图书不可删除")
    void deleteBookSyncsStructuresAndProtectsBorrowedBooks() throws Exception {
        BookManager manager = newManager();
        assertThrows(BookNotFoundException.class, () -> manager.deleteBook(null));
        assertThrows(BookNotFoundException.class, () -> manager.deleteBook(""));
        assertThrows(BookNotFoundException.class, () -> manager.deleteBook("B999"));

        Student student = new Student("S001", "王小明", "STU001");
        assertTrue(manager.borrowBook("B006", student));
        assertFalse(manager.deleteBook("B006"), "借出图书不能删除");
        assertEquals(9, manager.getBookCount());
        assertStructuresInSync(manager, 9);

        assertTrue(manager.deleteBook("B001"));
        assertEquals(8, manager.getBookCount());
        assertThrows(BookNotFoundException.class, () -> manager.findBookById("B001"));
        assertNotNull(manager.findBookById("B002"));
        assertNotNull(manager.findBookById("B009"));
        assertStructuresInSync(manager, 8);
        List<Book> available = manager.getAvailableBooks();
        assertEquals(7, available.size(), "9 本中 B006 已借出、B001 已删除，可借列表应为 7 本");
        assertEquals("B002", available.get(0).getId());
        assertFalse(available.stream().anyMatch(book -> "B001".equals(book.getId())));
        assertThrows(BookNotFoundException.class, () -> manager.deleteBook("B001"));
        assertStructuresInSync(manager, 8);
    }

    @Test
    @DisplayName("按编号查找：不存在、空串或 null 抛出 BookNotFoundException，消息包含原编号")
    void findBookByIdHandlesNullAndUnknown() throws Exception {
        BookManager manager = newManager();
        assertTrue(assertThrows(BookNotFoundException.class, () -> manager.findBookById(null))
                .getMessage().contains("null"));
        assertThrows(BookNotFoundException.class, () -> manager.findBookById(""));
        BookNotFoundException missing = assertThrows(BookNotFoundException.class,
                () -> manager.findBookById("B999"));
        assertTrue(missing.getMessage().contains("B999"));
        assertNotNull(manager.findBookById("B005"));
    }

    @Test
    @DisplayName("Stream 可借/已借列表随状态变化，返回新列表且修改快照不影响内部")
    void availableAndBorrowedListsReflectStateAndAreDefensiveCopies() throws Exception {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        assertEquals(9, manager.getAvailableBooks().size());
        assertEquals(0, manager.getBorrowedBooks().size());

        List<Book> beforeBorrow = manager.getAvailableBooks();
        assertTrue(manager.borrowBook("B001", student));
        List<Book> available = manager.getAvailableBooks();
        List<Book> borrowed = manager.getBorrowedBooks();
        assertNotSame(beforeBorrow, available, "每次查询应返回新列表");
        assertEquals(9, beforeBorrow.size(), "之前取得的列表是快照，不随借阅改变");
        assertEquals(8, available.size());
        assertEquals(1, borrowed.size());
        assertEquals("B001", borrowed.get(0).getId());
        assertEquals(9, available.size() + borrowed.size());
        assertFalse(available.stream().anyMatch(book -> "B001".equals(book.getId())));

        available.set(0, null);
        borrowed.clear();
        assertNotNull(manager.findBookById("B002"));
        assertNotNull(manager.findBookById("B001"));
        assertEquals(8, manager.getAvailableBooks().size());
        assertEquals(1, manager.getBorrowedBooks().size());

        assertTrue(manager.returnBook("B001"));
        assertEquals(9, manager.getAvailableBooks().size());
        assertEquals(0, manager.getBorrowedBooks().size());
    }

    @Test
    @DisplayName("借阅委托领域规则：学生可借教材，不能借参考书；教师可借参考书；管理员不可借")
    void borrowBookAppliesDomainRules() throws Exception {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        Teacher teacher = new Teacher("T001", "张教授", "TEA001");
        Librarian librarian = new Librarian("L001", "管理员", "EMP001");

        assertThrows(BookNotFoundException.class, () -> manager.borrowBook(null, student));
        assertThrows(BookNotFoundException.class, () -> manager.borrowBook("B999", student));
        assertFalse(manager.borrowBook("B001", null));
        assertThrows(BookNotAvailableException.class, () -> manager.borrowBook("B001", librarian));
        BookNotAvailableException referenceForbidden = assertThrows(BookNotAvailableException.class,
                () -> manager.borrowBook("B004", student));
        assertTrue(referenceForbidden.getMessage().contains("B004"));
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
        assertThrows(BookNotAvailableException.class, () -> manager.borrowBook("B001", teacher),
                "已借出的图书不能再次借阅");

        assertTrue(manager.borrowBook("B004", teacher));
        Book reference = manager.findBookById("B004");
        assertEquals("T001", reference.getBorrowerId());
        assertEquals(1, teacher.getBorrowedCount());
        long teacherDays = (reference.getDueDate().getTime() - reference.getBorrowDate().getTime()) / ONE_DAY_MILLIS;
        assertTrue(teacherDays >= 29 && teacherDays <= 31, "教师借参考书应为约 30 天，实际 " + teacherDays);
    }

    @Test
    @DisplayName("学生达到借阅上限后继续借阅抛出 BorrowLimitExceededException，消息含用户与上限")
    void borrowAtLimitThrowsBorrowLimitExceededException() throws Exception {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        for (String id : new String[]{"B001", "B002", "B003", "B006", "B007"}) {
            assertTrue(manager.borrowBook(id, student));
        }
        assertEquals(5, student.getBorrowedCount());
        BorrowLimitExceededException limit = assertThrows(BorrowLimitExceededException.class,
                () -> manager.borrowBook("B008", student));
        assertTrue(limit.getMessage().contains("S001"));
        assertTrue(limit.getMessage().contains("5"));
        assertTrue(manager.findBookById("B008").isAvailable(), "达到上限时不应改变图书状态");
    }

    @Test
    @DisplayName("归还同步图书状态、借阅信息与用户数量；重复归还失败")
    void returnBookRestoresStateAndUserCount() throws Exception {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        assertTrue(manager.borrowBook("B001", student));
        assertThrows(BookNotFoundException.class, () -> manager.returnBook(null));
        assertThrows(BookNotFoundException.class, () -> manager.returnBook("B999"));
        assertFalse(manager.returnBook("B002"), "在馆图书不能归还");

        assertTrue(manager.returnBook("B001"));
        Book book = manager.findBookById("B001");
        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
        assertNull(book.getBorrowDate());
        assertNull(book.getDueDate());
        assertEquals(0, student.getBorrowedCount());
        assertEquals(9, manager.getAvailableBooks().size());
        assertEquals(0, manager.getBorrowedBooks().size());
        assertFalse(manager.returnBook("B001"));
    }

    @Test
    @DisplayName("Stream 过滤指定用户借阅并按应还日期升序，无匹配或空编号返回空列表")
    void borrowedBooksByUserAreSortedByDueDateAscending() throws Exception {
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

        List<Book> sorted = manager.getBooksBorrowedByUser("S900");
        assertEquals(3, sorted.size());
        assertEquals("X001", sorted.get(0).getId());
        assertEquals("X003", sorted.get(1).getId());
        assertEquals("X002", sorted.get(2).getId());
        assertTrue(sorted.get(0).getDueDate().getTime() <= sorted.get(1).getDueDate().getTime());
        assertTrue(sorted.get(1).getDueDate().getTime() <= sorted.get(2).getDueDate().getTime());

        assertEquals(0, manager.getBooksBorrowedByUser("S999").size());
        assertEquals(0, manager.getBooksBorrowedByUser(null).size());
        assertEquals(0, manager.getBooksBorrowedByUser("").size());
        assertEquals(3, manager.getBorrowedBooks().size());
        assertEquals(9, manager.getAvailableBooks().size());
    }

    @Test
    @DisplayName("displayAllBooks 输出格式化列表、状态、ISBN、书名与作者")
    void displayAllBooksFormatsInformation() throws Exception {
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
    @DisplayName("displayStatistics 使用 Stream 统计总量、可借、已借，并输出泛型容器数量而非容量")
    void displayStatisticsCounts() throws Exception {
        BookManager manager = newManager();
        Student student = new Student("S001", "王小明", "STU001");
        assertTrue(manager.borrowBook("B001", student));
        String output = capture(manager::displayStatistics);
        assertTrue(output.contains("=== 图书统计信息 ==="));
        assertTrue(output.contains("总图书数量: 9"));
        assertTrue(output.contains("可借阅图书: 8"));
        assertTrue(output.contains("已借出图书: 1"));
        assertTrue(output.contains("泛型容器中的图书数量: 9"));
        assertFalse(output.contains("可用容量"));
    }

    @Test
    @DisplayName("formatBookInfo 对 null 返回占位文字，正常图书包含关键字段")
    void formatBookInfoHandlesNull() throws Exception {
        BookManager manager = newManager();
        assertEquals("（空记录）", manager.formatBookInfo(null));
        String formatted = manager.formatBookInfo(manager.findBookById("B002"));
        assertTrue(formatted.contains("B002"));
        assertTrue(formatted.contains("算法导论"));
        assertTrue(formatted.contains("Erich Gamma"));
        assertTrue(formatted.contains("978-7-111-07575-2"));
    }

    @Test
    @DisplayName("清空全部图书后显示与统计安全，三结构均为空")
    void emptyManagerDisplayAndStatistics() throws Exception {
        BookManager manager = newManager();
        for (int i = 1; i <= 9; i++) {
            assertTrue(manager.deleteBook(String.format("B%03d", i)));
        }
        assertEquals(0, manager.getBookCount());
        assertTrue(manager.getAvailableBooks().isEmpty());
        assertTrue(manager.getBorrowedBooks().isEmpty());
        assertStructuresInSync(manager, 0);

        String listOutput = capture(manager::displayAllBooks);
        assertTrue(listOutput.contains("当前没有图书"));
        String statsOutput = capture(manager::displayStatistics);
        assertTrue(statsOutput.contains("总图书数量: 0"));
        assertTrue(statsOutput.contains("可借阅图书: 0"));
        assertTrue(statsOutput.contains("已借出图书: 0"));
        assertTrue(statsOutput.contains("泛型容器中的图书数量: 0"));
        assertFalse(statsOutput.contains("可用容量"));
    }

    @Test
    @DisplayName("重复调用 initSampleBooks 不产生重复记录，并能补回被删除的示例书")
    void initSampleBooksIsIdempotentAndRestoresDeleted() throws Exception {
        BookManager manager = newManager();
        assertTrue(manager.deleteBook("B001"));
        assertTrue(manager.deleteBook("B009"));
        assertEquals(7, manager.getBookCount());
        assertStructuresInSync(manager, 7);

        String output = capture(manager::initSampleBooks);
        assertTrue(output.contains("------批量添加一些示例图书------"));
        assertEquals(9, manager.getBookCount());
        assertNotNull(manager.findBookById("B001"));
        assertNotNull(manager.findBookById("B009"));
        assertStructuresInSync(manager, 9);

        capture(manager::initSampleBooks);
        assertEquals(9, manager.getBookCount(), "重复初始化不应追加重复编号");
        assertStructuresInSync(manager, 9);
    }
}
