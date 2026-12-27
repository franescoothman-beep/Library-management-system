package manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import exception.BookNotAvailableException;
import exception.BookNotFoundException;
import exception.LibraryException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.function.Supplier;
import model.Book;
import model.BookCategory;
import model.BorrowRecord;
import model.Student;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import util.SystemLogger;

/**
 * 阶段 6 图书管理拓展测试：搜索、修改、借阅历史与关键操作日志。
 */
class BookManagerStage6Test {

    @TempDir
    Path tempDir;

    private Path originalPath;
    private boolean originalEnabled;

    @BeforeEach
    void redirectLog() {
        originalPath = SystemLogger.getLogFile();
        originalEnabled = SystemLogger.isEnabled();
        SystemLogger.setLogFile(tempDir.resolve("logs").resolve("library.log"));
        SystemLogger.setEnabled(true);
    }

    @AfterEach
    void restoreLog() {
        SystemLogger.setLogFile(originalPath);
        SystemLogger.setEnabled(originalEnabled);
    }

    private static <T> T quietly(Supplier<T> supplier) {
        PrintStream original = System.out;
        try (PrintStream sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8)) {
            System.setOut(sink);
            return supplier.get();
        } finally {
            System.setOut(original);
        }
    }

    private static Student student(String id, String name) {
        return new Student(id, name, "STU-" + id);
    }

    @Test
    @DisplayName("图书搜索匹配编号、书名、作者、ISBN、分类并忽略大小写，空关键词返回空列表")
    void searchesBooksByMultipleFields() {
        BookManager manager = quietly(BookManager::new);

        List<Book> javaBooks = manager.searchBooks("  JAVA  ");
        assertEquals(2, javaBooks.size());
        assertTrue(javaBooks.stream().anyMatch(book -> book.getId().equals("B001")));
        assertTrue(javaBooks.stream().anyMatch(book -> book.getId().equals("B004")));

        assertEquals(1, manager.searchBooks("eckel").size());
        assertEquals("B001", manager.searchBooks("eckel").get(0).getId());
        assertEquals("B005", manager.searchBooks("978-7-111-12575-8").get(0).getId());
        assertEquals("B008", manager.searchBooks("B008").get(0).getId());
        List<Book> novels = manager.searchBooks("小说");
        assertEquals(2, novels.size());
        assertTrue(novels.stream().allMatch(book -> book.getCategory() == BookCategory.FICTION));

        assertTrue(manager.searchBooks(null).isEmpty());
        assertTrue(manager.searchBooks("   ").isEmpty());
        assertTrue(manager.searchBooks("不存在的关键词").isEmpty());
        javaBooks.clear();
        assertEquals(2, manager.searchBooks("java").size());
    }

    @Test
    @DisplayName("修改图书信息：成功更新字段并去空白；空白书名拒绝且不修改；null 分类保留原值")
    void updatesBookMetadataAndValidates() throws Exception {
        BookManager manager = quietly(BookManager::new);
        Book original = manager.findBookById("B001");

        assertFalse(manager.updateBook("B001", "   ", "新作者", "新ISBN", BookCategory.FICTION));
        assertEquals("Java编程思想", original.getTitle());
        assertEquals("Bruce Eckel", original.getAuthor());
        assertEquals(BookCategory.TEXTBOOK, original.getCategory());

        assertTrue(manager.updateBook("B001", "  Java编程思想（第2版）  ", "  Bruce Eckel  ", "  ISBN-NEW  ", null));
        Book updated = manager.findBookById("B001");
        assertEquals("Java编程思想（第2版）", updated.getTitle());
        assertEquals("Bruce Eckel", updated.getAuthor());
        assertEquals("ISBN-NEW", updated.getISBN());
        assertEquals(BookCategory.TEXTBOOK, updated.getCategory());
        assertTrue(updated.isAvailable());

        assertTrue(manager.updateBook("B002", "算法导论（第3版）", null, null, BookCategory.REFERENCE_BOOK));
        Book second = manager.findBookById("B002");
        assertEquals("", second.getAuthor());
        assertEquals("", second.getISBN());
        assertEquals(BookCategory.REFERENCE_BOOK, second.getCategory());
        assertThrows(BookNotFoundException.class, () ->
                manager.updateBook("B999", "不存在", "作者", "ISBN", BookCategory.FICTION));
    }

    @Test
    @DisplayName("修改已借出图书的基础信息不改变借阅状态、借阅者、日期与用户计数")
    void updatingBorrowedBookKeepsBorrowState() throws Exception {
        BookManager manager = quietly(BookManager::new);
        Student student = student("S001", "王小明");
        assertTrue(manager.borrowBook("B001", student));
        Book borrowed = manager.findBookById("B001");
        Date borrowDate = borrowed.getBorrowDate();
        Date dueDate = borrowed.getDueDate();

        assertTrue(manager.updateBook("B001", "Java编程思想（第2版）", "Bruce Eckel",
                "ISBN-NEW", BookCategory.REFERENCE_BOOK));
        Book updated = manager.findBookById("B001");
        assertEquals("Java编程思想（第2版）", updated.getTitle());
        assertEquals(BookCategory.REFERENCE_BOOK, updated.getCategory());
        assertFalse(updated.isAvailable());
        assertEquals("S001", updated.getBorrowerId());
        assertEquals(1, student.getBorrowedCount());
        assertEquals(borrowDate, updated.getBorrowDate());
        assertEquals(dueDate, updated.getDueDate());
        assertEquals("Java编程思想", manager.getBorrowHistory().get(0).getBookTitle());
    }

    @Test
    @DisplayName("借阅历史：借阅生成记录、归还回填时间；最新在前、按用户过滤并返回防御副本")
    void recordsAndFiltersBorrowHistory() throws Exception {
        BookManager manager = quietly(BookManager::new);
        assertTrue(manager.getBorrowHistory().isEmpty());
        Student student = student("S001", "王小明");

        assertTrue(manager.borrowBook("B001", student));
        assertTrue(manager.borrowBook("B002", student));
        List<BorrowRecord> all = manager.getBorrowHistory();
        assertEquals(2, all.size());
        assertEquals(2L, all.get(0).getRecordId());
        assertEquals("B002", all.get(0).getBookId());
        assertEquals("S001", all.get(0).getUserId());
        assertEquals("王小明", all.get(0).getUserName());
        assertEquals("借阅中", all.get(0).getStatus());
        assertNotNull(all.get(0).getBorrowDate());
        assertNotNull(all.get(0).getDueDate());
        assertFalse(all.get(0).isReturned());

        assertTrue(manager.returnBook("B001"));
        List<BorrowRecord> mine = manager.getBorrowHistoryByUser("S001");
        assertEquals(2, mine.size());
        BorrowRecord returned = mine.stream()
                .filter(record -> record.getBookId().equals("B001"))
                .findFirst().orElseThrow();
        assertTrue(returned.isReturned());
        assertNotNull(returned.getReturnDate());
        assertEquals("已归还", returned.getStatus());
        assertFalse(mine.stream().filter(record -> record.getBookId().equals("B002")).findFirst().orElseThrow().isReturned());
        assertTrue(manager.getBorrowHistoryByUser("S002").isEmpty());
        assertTrue(manager.getBorrowHistoryByUser(null).isEmpty());
        assertTrue(manager.getBorrowHistoryByUser("").isEmpty());

        all.clear();
        mine.clear();
        assertEquals(2, manager.getBorrowHistory().size());
        assertEquals(2, manager.getBorrowHistoryByUser("S001").size());
        assertEquals("（空记录）", manager.formatBorrowRecord(null));
        String formatted = manager.formatBorrowRecord(returned);
        assertTrue(formatted.contains("记录 #1"));
        assertTrue(formatted.contains("用户: S001/王小明"));
        assertTrue(formatted.contains("图书: B001/Java编程思想"));
        assertTrue(formatted.contains("状态: 已归还"));
    }

    @Test
    @DisplayName("借阅历史保存借阅时快照：之后改名、修改图书或删除图书都不改变历史")
    void historyKeepsSnapshotAfterChanges() throws Exception {
        BookManager manager = quietly(BookManager::new);
        Student student = student("S001", "王小明");
        assertTrue(manager.borrowBook("B001", student));
        assertTrue(manager.returnBook("B001"));
        student.setName("王小明（改名后）");
        assertTrue(manager.updateBook("B001", "改版书名", "新作者", "新ISBN", BookCategory.FICTION));
        assertTrue(manager.deleteBook("B001"));

        BorrowRecord record = manager.getBorrowHistory().get(0);
        assertEquals("B001", record.getBookId());
        assertEquals("Java编程思想", record.getBookTitle());
        assertEquals("S001", record.getUserId());
        assertEquals("王小明", record.getUserName());
        assertEquals("已归还", record.getStatus());
        assertTrue(manager.getBorrowHistoryByUser("S001").stream()
                .anyMatch(item -> item.getRecordId() == record.getRecordId()));
    }

    @Test
    @DisplayName("关键操作写入日志：借阅/归还/修改/增删成功为 INFO，借阅失败与重复编号为 WARN")
    void logsKeyBookOperations() throws Exception {
        BookManager manager = quietly(BookManager::new);
        Student student = student("S001", "王小明");
        Student other = student("S002", "李小红");

        assertTrue(manager.borrowBook("B001", student));
        assertThrows(BookNotAvailableException.class, () -> manager.borrowBook("B001", other));
        assertTrue(manager.returnBook("B001"));
        assertTrue(manager.updateBook("B001", "Java编程思想（第2版）", "Bruce Eckel", "ISBN-NEW", BookCategory.TEXTBOOK));
        assertTrue(manager.addBook(new Book("B100", "测试图书", "测试作者", "ISBN-B100", BookCategory.FICTION)));
        assertThrows(LibraryException.class, () ->
                manager.addBook(new Book("B100", "重复图书", "作者", "ISBN", BookCategory.FICTION)));
        assertTrue(manager.deleteBook("B100"));
        assertTrue(manager.deleteBook("B002"));
        assertThrows(BookNotFoundException.class, () -> manager.borrowBook("B999", student));

        String log = Files.readString(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertTrue(log.contains(" | INFO | BORROW | 借阅成功：用户=S001/王小明，图书=B001/Java编程思想"));
        assertTrue(log.contains(" | WARN | BORROW | 借阅失败：图书已借出"));
        assertTrue(log.contains(" | INFO | RETURN | 归还成功：用户=S001，图书=B001/Java编程思想"));
        assertTrue(log.contains(" | INFO | BOOK_UPDATE | 修改图书信息成功：图书ID=B001"));
        assertTrue(log.contains(" | INFO | BOOK_ADD | 添加图书成功：图书ID=B100"));
        assertTrue(log.contains(" | WARN | BOOK_ADD | 添加图书失败：图书编号已存在，图书ID=B100"));
        assertTrue(log.contains(" | INFO | BOOK_DELETE | 删除图书成功：图书ID=B100"));
        assertTrue(log.contains(" | WARN | BORROW | 借阅失败：图书不存在，图书ID=B999"));
    }

    @Test
    @DisplayName("日志路径不可写时只提示简短错误，借阅/归还业务结果与借阅历史不受影响")
    void loggingFailureDoesNotBreakBorrowBusiness() throws Exception {
        BookManager manager = quietly(BookManager::new);
        Student student = student("S001", "王小明");
        Path blockingFile = tempDir.resolve("not-a-directory");
        Files.writeString(blockingFile, "occupied", StandardCharsets.UTF_8);
        SystemLogger.setLogFile(blockingFile.resolve("library.log"));

        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        boolean borrowed;
        boolean returned;
        try (PrintStream capture = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            borrowed = manager.borrowBook("B001", student);
            returned = manager.returnBook("B001");
            capture.flush();
        } finally {
            System.setErr(originalErr);
        }

        assertTrue(borrowed, "日志写入失败不应导致借阅失败");
        assertTrue(returned, "日志写入失败不应导致归还失败");
        Book book = manager.findBookById("B001");
        assertTrue(book.isAvailable());
        assertEquals(0, student.getBorrowedCount());
        List<BorrowRecord> history = manager.getBorrowHistory();
        assertEquals(1, history.size());
        assertTrue(history.get(0).isReturned());
        String message = errors.toString(StandardCharsets.UTF_8);
        assertTrue(message.contains("日志写入失败："));
        assertFalse(message.contains("Exception"));
    }
}
