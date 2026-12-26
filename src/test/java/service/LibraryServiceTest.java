package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Supplier;
import exception.BookNotAvailableException;
import exception.BookNotFoundException;
import exception.BorrowLimitExceededException;
import exception.LibraryException;
import exception.UserNotFoundException;
import manager.BookManager;
import manager.UserManager;
import model.Book;
import model.BookCategory;
import model.Student;
import model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 业务层单元测试：验证 LibraryService 对两个集合管理类的协调、业务校验、列表查询与展示委托。
 */
class LibraryServiceTest {

    private BookManager bookManager;
    private UserManager userManager;
    private LibraryService service;

    @BeforeEach
    void setUp() throws Exception {
        bookManager = quietly(BookManager::new);
        userManager = quietly(UserManager::new);
        service = new LibraryService(bookManager, userManager);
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

    @Test
    @DisplayName("默认构造加载 9 本图书与 6 个用户")
    void defaultConstructorLoadsSampleData() throws Exception {
        LibraryService defaultService = quietly(LibraryService::new);

        assertEquals(9, defaultService.getBookCount());
        assertEquals(6, defaultService.getUserCount());
        assertNotNull(defaultService.findBookById("B001"));
        assertEquals("Java编程思想", defaultService.findBookById("B001").getTitle());
        assertNotNull(defaultService.findUserById("S001"));
        assertEquals("王小明", defaultService.findUserById("S001").getName());
    }

    @Test
    @DisplayName("构造时拒绝空的数据层依赖")
    void constructorRejectsNullDependencies() throws Exception {
        NullPointerException bookError = assertThrows(NullPointerException.class,
                () -> new LibraryService(null, userManager));
        assertEquals("图书管理器不能为空", bookError.getMessage());

        NullPointerException userError = assertThrows(NullPointerException.class,
                () -> new LibraryService(bookManager, null));
        assertEquals("用户管理器不能为空", userError.getMessage());
    }

    @Test
    @DisplayName("登录按编号查找，忽略首尾空白并拒绝空值、空白与未知编号")
    void loginTrimsIdAndRejectsInvalidInput() throws Exception {
        User user = service.login("  S001  ");

        assertNotNull(user);
        assertEquals("S001", user.getId());
        assertNull(service.login(null));
        assertNull(service.login(""));
        assertNull(service.login("   "));
        assertNull(service.login("X999"));
    }

    @Test
    @DisplayName("借阅拒绝空借阅人、管理员、未知图书和已借出图书")
    void borrowRejectsIneligibleRequests() throws Exception {
        User librarian = service.findUserById("L001");
        User student = service.findUserById("S001");
        User otherStudent = service.findUserById("S002");

        assertFalse(service.borrowBook("B001", null));
        assertFalse(service.borrowBook("B001", librarian));
        assertThrows(BookNotFoundException.class, () -> service.borrowBook("B999", student));
        assertThrows(BookNotFoundException.class, () -> service.borrowBook(null, student));
        assertTrue(service.borrowBook("B001", student));
        assertEquals("S001", service.findBookById("B001").getBorrowerId());
        assertNotNull(service.findBookById("B001").getDueDate());
        assertEquals(1, student.getBorrowedCount());
        assertThrows(BookNotAvailableException.class, () -> service.borrowBook("B001", otherStudent));
        assertEquals(0, otherStudent.getBorrowedCount());
    }

    @Test
    @DisplayName("学生达到 5 本上限后业务层抛出 BorrowLimitExceededException，状态保持不变")
    void borrowEnforcesBorrowLimit() throws Exception {
        User student = service.findUserById("S001");
        String[] firstFive = {"B001", "B002", "B003", "B006", "B007"};
        for (String bookId : firstFive) {
            assertTrue(service.borrowBook(bookId, student), "应能借阅 " + bookId);
        }

        assertEquals(5, student.getBorrowedCount());
        assertFalse(student.canBorrow());
        BorrowLimitExceededException limit = assertThrows(BorrowLimitExceededException.class,
                () -> service.borrowBook("B008", student));
        assertTrue(limit.getMessage().contains("S001"));
        assertTrue(limit.getMessage().contains("5"));
        assertEquals(5, student.getBorrowedCount());
        assertTrue(service.findBookById("B008").isAvailable());
        assertTrue(service.borrowBook("B008", service.findUserById("S002")));
    }

    @Test
    @DisplayName("学生不能借参考书，教师可以；归还后恢复可借")
    void borrowReferenceRulesByRole() throws Exception {
        User student = service.findUserById("S001");
        User teacher = service.findUserById("T001");

        BookNotAvailableException referenceForbidden = assertThrows(BookNotAvailableException.class,
                () -> service.borrowBook("B004", student));
        assertTrue(referenceForbidden.getMessage().contains("B004"));
        assertEquals(0, student.getBorrowedCount());
        assertTrue(service.borrowBook("B004", teacher));
        assertEquals("T001", service.findBookById("B004").getBorrowerId());
        assertEquals(1, teacher.getBorrowedCount());
        assertFalse(service.returnBook("B004", student));
        assertTrue(service.returnBook("B004", teacher));
        assertTrue(service.findBookById("B004").isAvailable());
        assertEquals(0, teacher.getBorrowedCount());
    }

    @Test
    @DisplayName("归还只能由借阅人本人完成，且不能重复归还或归还未知图书")
    void returnRequiresBorrowerAndRestoresState() throws Exception {
        User student = service.findUserById("S001");
        User otherStudent = service.findUserById("S002");
        assertTrue(service.borrowBook("B001", student));

        assertFalse(service.returnBook("B001", null));
        assertFalse(service.returnBook("B001", otherStudent));
        assertThrows(BookNotFoundException.class, () -> service.returnBook("B999", student));
        assertTrue(service.returnBook("B001", student));
        assertFalse(service.returnBook("B001", student));
        assertTrue(service.findBookById("B001").isAvailable());
        assertNull(service.findBookById("B001").getBorrowerId());
        assertEquals(0, student.getBorrowedCount());
    }

    @Test
    @DisplayName("删除用户时禁止删除当前操作人、有借阅的用户与不存在的用户")
    void deleteUserProtectsCurrentOperatorAndBorrowers() throws Exception {
        User librarian = service.findUserById("L001");

        assertFalse(service.deleteUser("L001", librarian));
        assertNotNull(service.findUserById("L001"));
        assertTrue(service.deleteUser("S003", librarian));
        assertThrows(UserNotFoundException.class, () -> service.findUserById("S003"));
        assertThrows(UserNotFoundException.class, () -> service.deleteUser("S003", librarian));

        User student = service.findUserById("S001");
        assertTrue(service.borrowBook("B001", student));
        assertFalse(service.deleteUser("S001", librarian));
        assertNotNull(service.findUserById("S001"));
        assertTrue(service.returnBook("B001", student));
        assertTrue(service.deleteUser("S001", librarian));
        assertThrows(UserNotFoundException.class, () -> service.findUserById("S001"));

        assertFalse(service.deleteUser(null, librarian));
        assertFalse(service.deleteUser("S002", null));
    }

    @Test
    @DisplayName("图书新增、删除委托数据层，并拒绝重复、空值与已借出图书")
    void bookMaintenanceDelegatesToBookManager() throws Exception {
        Book book = new Book("B100", "软件测试", "测试作者", "ISBN-B100", BookCategory.TEXTBOOK);

        assertTrue(service.addBook(book));
        assertEquals(10, service.getBookCount());
        assertNotNull(service.findBookById("B100"));
        assertThrows(LibraryException.class,
                () -> service.addBook(new Book("B100", "重复编号", "作者", "ISBN-DUP", BookCategory.FICTION)));
        assertThrows(LibraryException.class, () -> service.addBook(null));
        assertEquals(10, service.getBookCount());

        User student = service.findUserById("S002");
        assertTrue(service.borrowBook("B100", student));
        assertFalse(service.deleteBook("B100"));
        assertNotNull(service.findBookById("B100"));
        assertTrue(service.returnBook("B100", student));
        assertTrue(service.deleteBook("B100"));
        assertThrows(BookNotFoundException.class, () -> service.findBookById("B100"));
        assertThrows(BookNotFoundException.class, () -> service.deleteBook("B100"));
        assertThrows(BookNotFoundException.class, () -> service.deleteBook(null));
        assertEquals(9, service.getBookCount());
    }

    @Test
    @DisplayName("用户新增、搜索、类型筛选、改名与删除委托数据层")
    void userMaintenanceDelegatesToUserManager() throws Exception {
        Student student = new Student("S010", "张三", "STU010");

        assertTrue(service.addUser(student));
        assertThrows(LibraryException.class,
                () -> service.addUser(new Student("S010", "重复编号", "STU011")));
        assertThrows(LibraryException.class, () -> service.addUser(null));
        assertEquals(7, service.getUserCount());

        List<User> found = service.searchUsersByName("小红");
        assertEquals(1, found.size());
        assertEquals("S002", found.get(0).getId());
        assertEquals(4, service.getUsersByType("student").size());
        assertEquals(2, service.getUsersByType("  TEACHER  ").size());

        assertTrue(service.updateUser("S010", "  李四  "));
        assertEquals("李四", service.findUserById("S010").getName());
        UserNotFoundException missing = assertThrows(UserNotFoundException.class,
                () -> service.updateUser("S999", "未知用户"));
        assertTrue(missing.getMessage().contains("S999"));
        assertFalse(service.updateUser("S010", "   "));
        assertEquals("李四", service.findUserById("S010").getName());

        User librarian = service.findUserById("L001");
        assertTrue(service.deleteUser("S010", librarian));
        assertThrows(UserNotFoundException.class, () -> service.findUserById("S010"));
        assertEquals(6, service.getUserCount());
    }

    @Test
    @DisplayName("查询方法返回 List 新列表，修改快照不影响内部，借阅状态实时反映在可借、已借与个人借阅列表")
    void queriesReturnDefensiveCopies() throws Exception {
        assertEquals(9, service.getAvailableBooks().size());
        assertEquals(0, service.getBorrowedBooks().size());
        assertEquals(0, service.getBorrowedBooksByUser("S001").size());
        assertEquals(0, service.getBorrowedBooksByUser(null).size());

        List<Book> available = service.getAvailableBooks();
        List<Book> again = service.getAvailableBooks();
        assertNotSame(available, again, "每次查询应返回新列表");
        available.clear();
        assertEquals(9, service.getAvailableBooks().size());

        User student = service.findUserById("S001");
        assertTrue(service.borrowBook("B001", student));
        assertEquals(8, service.getAvailableBooks().size());
        assertEquals(1, service.getBorrowedBooks().size());
        assertEquals("B001", service.getBorrowedBooks().get(0).getId());

        List<Book> mine = service.getBorrowedBooksByUser("S001");
        assertEquals(1, mine.size());
        assertEquals("B001", mine.get(0).getId());
        mine.clear();
        assertEquals("B001", service.getBorrowedBooksByUser("S001").get(0).getId());
    }

    @Test
    @DisplayName("格式化方法委托数据层，空记录返回占位文本")
    void formattingDelegatesToManagers() throws Exception {
        String bookInfo = service.formatBookInfo(service.findBookById("B001"));
        String userInfo = service.formatUserInfo(service.findUserById("S001"));

        assertTrue(bookInfo.contains("B001"));
        assertTrue(bookInfo.contains("Java编程思想"));
        assertTrue(userInfo.contains("S001"));
        assertTrue(userInfo.contains("王小明"));
        assertEquals("（空记录）", service.formatBookInfo(null));
        assertEquals("（空记录）", service.formatUserInfo(null));
    }

    @Test
    @DisplayName("列表、分类统计与系统统计输出委托对应数据层")
    void displayMethodsDelegateToManagers() throws Exception {
        String allBooks = capture(() -> service.displayAllBooks());
        assertTrue(allBooks.contains("所有图书列表"));
        assertTrue(allBooks.contains("Java编程思想"));
        assertTrue(allBooks.contains("共 9 本图书"));

        String allUsers = capture(() -> service.displayAllUsers());
        assertTrue(allUsers.contains("所有用户列表"));
        assertTrue(allUsers.contains("王小明"));
        assertTrue(allUsers.contains("共 6 个用户"));

        String bookStats = capture(() -> service.displayBookStatistics());
        assertTrue(bookStats.contains("=== 图书统计信息 ==="));
        assertTrue(bookStats.contains("总图书数量: 9"));

        String userStats = capture(() -> service.displayUserStatistics());
        assertTrue(userStats.contains("=== 用户统计信息 ==="));
        assertTrue(userStats.contains("总用户数量: 6"));

        String systemStats = capture(() -> service.displaySystemStatistics());
        int bookIndex = systemStats.indexOf("=== 图书统计信息 ===");
        int userIndex = systemStats.indexOf("=== 用户统计信息 ===");
        assertTrue(bookIndex >= 0);
        assertTrue(userIndex > bookIndex);
        assertTrue(systemStats.contains("总图书数量: 9"));
        assertTrue(systemStats.contains("总用户数量: 6"));
        assertTrue(systemStats.contains("泛型容器中的图书数量: 9"));
        assertTrue(systemStats.contains("泛型容器中的用户数量: 6"));
    }

    @Test
    @DisplayName("可选 TreeSet 演示经业务层委托给用户管理器")
    void treeSetDemoDelegatesToUserManager() throws Exception {
        String output = capture(() -> service.demonstrateUserTreeSet());
        assertTrue(output.contains("=== TreeSet 按姓名排序演示 ==="));
        assertTrue(output.contains("TreeSet 去重后用户数量: 6"));
        assertTrue(output.contains("张教授"));
    }
}
