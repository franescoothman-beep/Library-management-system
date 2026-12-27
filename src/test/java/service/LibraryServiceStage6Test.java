package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import exception.BookNotFoundException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;
import manager.BookManager;
import manager.UserManager;
import model.Book;
import model.BookCategory;
import model.BorrowRecord;
import model.Librarian;
import model.Student;
import model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import util.SystemLogger;

/**
 * 阶段 6 业务层测试：新增委托、借阅历史、登录/登出与失败分支日志。
 */
class LibraryServiceStage6Test {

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

    private static LibraryService newService() {
        BookManager books = quietly(BookManager::new);
        UserManager users = quietly(UserManager::new);
        return new LibraryService(books, users);
    }

    @Test
    @DisplayName("登录成功、未知用户、空编号与登出均写入日志")
    void logsLoginAndLogout() throws Exception {
        LibraryService service = newService();
        User student = service.login("S001");
        assertNotNull(student);
        assertNull(service.login("X999"));
        assertNull(service.login("   "));
        service.logout(student);

        String log = Files.readString(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertTrue(log.contains(" | INFO | LOGIN | 登录成功：用户ID=S001，姓名=王小明，角色=STUDENT"));
        assertTrue(log.contains(" | WARN | LOGIN | 登录失败：用户不存在，用户ID=X999"));
        assertTrue(log.contains(" | WARN | LOGIN | 登录失败：用户ID为空"));
        assertTrue(log.contains(" | INFO | LOGOUT | 用户登出：用户ID=S001，姓名=王小明，角色=STUDENT"));
    }

    @Test
    @DisplayName("业务层委托搜索、修改图书与借阅历史查询，并格式化记录")
    void delegatesSearchUpdateAndHistory() throws Exception {
        LibraryService service = newService();
        assertEquals(2, service.searchBooks("java").size());
        assertTrue(service.updateBook("B001", "Java编程思想（第2版）", "Bruce Eckel",
                "ISBN-NEW", BookCategory.FICTION));
        Book updated = service.findBookById("B001");
        assertEquals("Java编程思想（第2版）", updated.getTitle());
        assertEquals(BookCategory.FICTION, updated.getCategory());
        assertThrows(BookNotFoundException.class, () ->
                service.updateBook("B999", "不存在", "作者", "ISBN", BookCategory.FICTION));

        assertTrue(service.getAllBorrowHistory().isEmpty());
        Student student = (Student) service.findUserById("S001");
        assertTrue(service.borrowBook("B001", student));
        List<BorrowRecord> history = service.getAllBorrowHistory();
        assertEquals(1, history.size());
        assertEquals("Java编程思想（第2版）", history.get(0).getBookTitle());
        assertEquals(1, service.getBorrowHistoryByUser("S001").size());
        String formatted = service.formatBorrowRecord(history.get(0));
        assertTrue(formatted.contains("图书: B001/Java编程思想（第2版）"));
        assertTrue(formatted.contains("状态: 借阅中"));
        history.clear();
        assertEquals(1, service.getAllBorrowHistory().size());
    }

    @Test
    @DisplayName("业务层借阅/归还成功与拒绝路径日志：空用户、管理员、非本人、图书不存在")
    void logsBorrowAndReturnPaths() throws Exception {
        LibraryService service = newService();
        Student student = (Student) service.findUserById("S001");
        Librarian librarian = (Librarian) service.findUserById("L001");

        assertFalse(service.borrowBook("B001", null));
        assertFalse(service.borrowBook("B001", librarian));
        assertTrue(service.borrowBook("B001", student));
        assertFalse(service.returnBook("B001", null));
        assertFalse(service.returnBook("B001", librarian));
        assertTrue(service.returnBook("B001", student));
        assertThrows(BookNotFoundException.class, () -> service.returnBook("B999", student));

        String log = Files.readString(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertTrue(log.contains(" | WARN | BORROW | 借阅失败：借阅用户为空，图书ID=B001"));
        assertTrue(log.contains(" | WARN | BORROW | 借阅失败：管理员不能借阅，用户ID=L001，图书ID=B001"));
        assertTrue(log.contains(" | INFO | BORROW | 借阅成功：用户=S001/王小明，图书=B001/Java编程思想"));
        assertTrue(log.contains(" | WARN | RETURN | 归还失败：归还用户为空，图书ID=B001"));
        assertTrue(log.contains(" | WARN | RETURN | 归还失败：不是借阅人本人，用户ID=L001，图书ID=B001"));
        assertTrue(log.contains(" | INFO | RETURN | 归还成功：用户=S001，图书=B001/Java编程思想"));
        assertTrue(log.contains(" | WARN | RETURN | 归还失败：图书不存在，图书ID=B999"));
    }

    @Test
    @DisplayName("空历史查询、空记录格式化与 null 登出安全；null 登录记录警告且不写登出日志")
    void handlesEmptyHistoryAndNullLogout() throws Exception {
        LibraryService service = newService();
        assertTrue(service.getAllBorrowHistory().isEmpty());
        assertTrue(service.getBorrowHistoryByUser(null).isEmpty());
        assertTrue(service.getBorrowHistoryByUser("").isEmpty());
        assertEquals("（空记录）", service.formatBorrowRecord(null));
        service.logout(null);
        assertNull(service.login(null));

        String log = Files.readString(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertTrue(log.contains(" | WARN | LOGIN | 登录失败：用户ID为空"));
        assertFalse(log.contains(" | INFO | LOGOUT |"));
    }
}
