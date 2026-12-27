package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import java.util.function.Supplier;
import manager.BookManager;
import manager.UserManager;
import model.Book;
import model.BookCategory;
import model.Student;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import service.LibraryService;
import util.SystemLogger;

/**
 * 阶段 6 控制台菜单流程测试：图书搜索、修改图书、借阅历史查询。
 */
class MenuStage6Test {

    @TempDir
    Path tempDir;

    private Path originalPath;
    private boolean originalEnabled;
    private LibraryService libraryService;

    @BeforeEach
    void setUp() {
        originalPath = SystemLogger.getLogFile();
        originalEnabled = SystemLogger.isEnabled();
        SystemLogger.setLogFile(tempDir.resolve("logs").resolve("library.log"));
        SystemLogger.setEnabled(true);
        BookManager bookManager = quietly(BookManager::new);
        UserManager userManager = quietly(UserManager::new);
        libraryService = new LibraryService(bookManager, userManager);
    }

    @AfterEach
    void tearDown() {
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

    private static String input(String... lines) {
        return String.join("\n", lines) + "\n";
    }

    private String runMenu(String input) {
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8);
             Scanner scanner = new Scanner(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                     StandardCharsets.UTF_8)) {
            System.setOut(capture);
            new Menu(libraryService, scanner).showMainMenu();
            capture.flush();
        } finally {
            System.setOut(original);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("访客图书搜索：命中、无结果、空关键词与取消均给出清晰提示")
    void guestCanSearchBooks() {
        String output = runMenu(input("3", "java", "3", "不存在的关键词", "3", "", "0", "0"));

        assertTrue(output.contains("3. 图书搜索"));
        assertTrue(output.contains("请输入搜索关键词（编号/书名/作者/ISBN/分类，0 取消）: "));
        assertTrue(output.contains("=== 搜索结果（共 2 本） ==="));
        assertTrue(output.contains("《Java编程思想》"));
        assertTrue(output.contains("《JavaEE》"));
        assertTrue(output.contains("未找到匹配的图书！"));
        assertTrue(output.contains("搜索失败：关键词不能为空，请重新输入！"));
        assertTrue(output.contains("已取消搜索。"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("普通用户菜单显示搜索与我的借阅历史，空历史有提示")
    void studentSeesNewOptionsAndSearches() {
        String output = runMenu(input("1", "S001", "5", "设计模式", "6", "0", "0"));

        assertTrue(output.contains("=== 学生/教师功能 ==="));
        assertTrue(output.contains("5. 图书搜索"));
        assertTrue(output.contains("6. 我的借阅历史"));
        assertTrue(output.contains("=== 搜索结果（共 1 本） ==="));
        assertTrue(output.contains("《设计模式》"));
        assertTrue(output.contains("当前没有借阅记录。"));
        assertTrue(output.contains("用户 王小明 已登出！"));
    }

    @Test
    @DisplayName("学生借阅后我的借阅历史显示借阅中，归还后同一条记录显示已归还")
    void studentSeesOwnBorrowHistoryLifecycle() {
        String output = runMenu(input("1", "S001", "2", "B001", "6", "3", "B001", "6", "0", "0"));

        assertTrue(output.contains("借阅成功！《Java编程思想》应还日期："));
        assertTrue(output.contains("=== 我的借阅历史（共 1 条） ==="));
        assertTrue(output.contains("记录 #1"));
        assertTrue(output.contains("用户: S001/王小明"));
        assertTrue(output.contains("图书: B001/Java编程思想"));
        assertTrue(output.contains("状态: 借阅中"));
        assertTrue(output.contains("归还成功！《Java编程思想》已归还。"));
        assertTrue(output.contains("状态: 已归还"));
        assertTrue(output.contains("我的借阅历史（共 1 条）"));
        assertEquals("S001", libraryService.getAllBorrowHistory().get(0).getUserId());
        assertTrue(libraryService.getAllBorrowHistory().get(0).isReturned());
    }

    @Test
    @DisplayName("管理员修改图书保留空输入字段；查询全部借阅历史并搜索图书")
    void librarianUpdatesBookAndQueriesHistoryAndSearch() throws Exception {
        Student student = (Student) libraryService.findUserById("S001");
        assertTrue(libraryService.borrowBook("B002", student));

        String output = runMenu(input(
                "1", "L001",
                "1", "3", "B001", "Java编程思想（第2版）", "", "", "2", "0",
                "5",
                "4", "设计模式",
                "0", "0"));

        assertTrue(output.contains("4. 图书搜索"));
        assertTrue(output.contains("5. 借阅历史查询"));
        assertTrue(output.contains("3. 修改图书信息"));
        assertTrue(output.contains("当前信息：ID: B001"));
        assertTrue(output.contains("修改成功！图书 B001 的信息已更新。"));
        assertTrue(output.contains("=== 全部借阅历史（共 1 条） ==="));
        assertTrue(output.contains("用户: S001/王小明"));
        assertTrue(output.contains("图书: B002/算法导论"));
        assertTrue(output.contains("状态: 借阅中"));
        assertTrue(output.contains("=== 搜索结果（共 1 本） ==="));
        assertTrue(output.contains("《设计模式》"));
        assertTrue(output.contains("用户 管理员 已登出！"));

        Book updated = libraryService.findBookById("B001");
        assertEquals("Java编程思想（第2版）", updated.getTitle());
        assertEquals("Bruce Eckel", updated.getAuthor());
        assertEquals("978-7-111-21382-6", updated.getISBN());
        assertEquals(BookCategory.REFERENCE_BOOK, updated.getCategory());
        assertTrue(updated.isAvailable());
        assertFalse(libraryService.findBookById("B002").isAvailable());
    }

    @Test
    @DisplayName("管理员修改图书：取消、空编号、未知图书均不修改原数据")
    void librarianUpdateValidationPaths() throws Exception {
        Book before = libraryService.findBookById("B001");
        String output = runMenu(input(
                "1", "L001",
                "1",
                "3", "0",
                "3", "",
                "3", "B999",
                "0", "0", "0"));

        assertTrue(output.contains("已取消修改图书。"));
        assertTrue(output.contains("修改失败：图书编号不能为空！"));
        assertTrue(output.contains("修改失败：未找到该图书！"));
        Book after = libraryService.findBookById("B001");
        assertEquals("Java编程思想", after.getTitle());
        assertEquals("Bruce Eckel", after.getAuthor());
        assertEquals("978-7-111-21382-6", after.getISBN());
        assertEquals(BookCategory.TEXTBOOK, after.getCategory());
        assertEquals(before.getCategory(), after.getCategory());
    }

    @Test
    @DisplayName("学生/教师菜单 1 可浏览全部图书，仍可进入搜索与借阅，不显示管理员菜单")
    void normalUserCanBrowseAllBooks() {
        String output = runMenu(input("1", "T001", "1", "5", "设计模式", "0", "0"));

        assertTrue(output.contains("=== 学生/教师功能 ==="));
        assertTrue(output.contains("1. 浏览全部图书"));
        assertTrue(output.contains("=== 所有图书列表 ==="));
        assertTrue(output.contains("共 9 本图书"));
        assertTrue(output.contains("《Java编程思想》"));
        assertTrue(output.contains("=== 搜索结果（共 1 本） ==="));
        assertFalse(output.contains("=== 管理员功能 ==="));
        assertTrue(output.contains("用户 张教授 已登出！"));
    }

    @Test
    @DisplayName("空关键词与空白关键词提示后留在搜索中重新输入，输入 0 可取消，未登录态不变")
    void blankSearchKeywordPromptsAgainUntilValidOrCancelled() {
        String output = runMenu(input("3", "", "   ", "三体", "3", "", "0", "0"));

        assertEquals(3, occurrences(output, "搜索失败：关键词不能为空，请重新输入！"));
        assertTrue(output.contains("=== 搜索结果（共 1 本） ==="));
        assertTrue(output.contains("《三体》"));
        assertTrue(output.contains("已取消搜索。"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("修改图书在书名、作者、ISBN 或分类步骤输入 0 均取消，原数据完全不变")
    void updateCancelAtEveryStepLeavesBookUnchanged() throws Exception {
        String output = runMenu(input(
                "1", "L001",
                "1",
                "3", "B001", "0",
                "3", "B001", "新书名", "0",
                "3", "B001", "新书名", "新作者", "0",
                "3", "B001", "新书名", "新作者", "新ISBN", "0",
                "0", "0", "0"));

        assertEquals(4, occurrences(output, "已取消修改图书。"));
        assertFalse(output.contains("修改成功"));
        Book after = libraryService.findBookById("B001");
        assertEquals("Java编程思想", after.getTitle());
        assertEquals("Bruce Eckel", after.getAuthor());
        assertEquals("978-7-111-21382-6", after.getISBN());
        assertEquals(BookCategory.TEXTBOOK, after.getCategory());
        assertTrue(after.isAvailable());
    }

    @Test
    @DisplayName("修改图书分类编号无效时提示重试，重试有效后一次保存新分类")
    void updateInvalidCategoryPromptsAgainAndThenSaves() throws Exception {
        String output = runMenu(input("1", "L001", "1", "3", "B001", "", "", "", "abc", "9", "3", "0", "0", "0"));

        assertEquals(2, occurrences(output, "修改失败：分类编号无效，请重新输入（0 取消，直接回车保留原分类）！"));
        assertEquals(1, occurrences(output, "修改成功！图书 B001 的信息已更新。"));
        Book after = libraryService.findBookById("B001");
        assertEquals("Java编程思想", after.getTitle());
        assertEquals("Bruce Eckel", after.getAuthor());
        assertEquals("978-7-111-21382-6", after.getISBN());
        assertEquals(BookCategory.FICTION, after.getCategory());
        assertTrue(after.isAvailable());
    }

    @Test
    @DisplayName("界面不直接写日志：登录/登出/退出日志归业务层与入口，删除自身由业务层记 WARN")
    void logsComeFromServiceAndEntryNotFromMenu() throws Exception {
        String output = runMenu(input("1", "", "1", "L001", "2", "2", "L001", "0", "0", "0"));

        assertTrue(output.contains("登录失败：用户ID不能为空！"));
        assertTrue(output.contains("删除失败：不能删除当前登录的管理员账户！"));
        String log = Files.readString(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertTrue(log.contains(" | WARN | LOGIN | 登录失败：用户ID为空"));
        assertTrue(log.contains(" | INFO | LOGIN | 登录成功：用户ID=L001，姓名=管理员，角色=LIBRARIAN"));
        assertTrue(log.contains(" | WARN | USER_DELETE | 删除用户失败：不能删除当前登录的管理员账户，用户ID=L001"));
        assertTrue(log.contains(" | INFO | LOGOUT | 用户登出：用户ID=L001，姓名=管理员，角色=LIBRARIAN"));
        assertFalse(log.contains(" | SYSTEM | 退出图书馆管理系统"), "Menu 不负责记录系统退出，退出日志由 LibrarySystem.start 记录");
    }

    private static int occurrences(String text, String token) {
        int count = 0;
        int from = 0;
        while (true) {
            int index = text.indexOf(token, from);
            if (index < 0) {
                return count;
            }
            count++;
            from = index + token.length();
        }
    }
}
