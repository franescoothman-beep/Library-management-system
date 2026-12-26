package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import exception.BookNotFoundException;
import exception.UserNotFoundException;
import manager.BookManager;
import manager.UserManager;
import model.Book;
import model.BookCategory;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import service.LibraryService;

/**
 * 通过脚本化输入驱动 Menu 的完整控制台流程测试。
 *
 * <p>每个测试构造独立的 BookManager/UserManager，经 {@link LibraryService} 注入 Menu；
 * 捕获 System.out 验证提示文本，同时检查菜单操作是否真正改变数据层与领域对象的状态。</p>
 */
class MenuTest {

    private BookManager bookManager;
    private UserManager userManager;
    private LibraryService libraryService;

    @BeforeEach
    void setUp() throws Exception {
        bookManager = quietly(BookManager::new);
        userManager = quietly(UserManager::new);
        libraryService = new LibraryService(bookManager, userManager);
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
    @DisplayName("未登录主菜单：浏览全部图书后退出")
    void browseBooksThenExit() throws Exception {
        String output = runMenu(input("2", "0"));
        assertTrue(output.contains("===== 简易图书馆管理系统 ====="));
        assertTrue(output.contains("1. 用户登录"));
        assertTrue(output.contains("2. 图书浏览"));
        assertTrue(output.contains("0. 退出系统"));
        assertTrue(output.contains("=== 所有图书列表 ==="));
        assertTrue(output.contains("ID: B001"));
        assertTrue(output.contains("《Java编程思想》"));
        assertTrue(output.contains("共 9 本图书"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("主菜单：非数字输入重新读取，非法编号提示后重新显示菜单")
    void invalidNumberAndInvalidChoiceReprompt() throws Exception {
        String output = runMenu(input("abc", "9", "0"));
        assertTrue(output.contains("请选择操作: 请输入有效的数字: "));
        assertTrue(output.contains("无效的选择，请重新输入！"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("登录：未知用户与空编号均失败并返回主菜单，不进入已登录菜单")
    void unknownAndBlankLoginRejected() throws Exception {
        String output = runMenu(input("1", "X999", "1", "", "0"));
        assertTrue(output.contains("登录失败：未找到该用户！"));
        assertTrue(output.contains("登录失败：用户ID不能为空！"));
        assertFalse(output.contains("登录成功"));
        assertFalse(output.contains("当前用户:"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("学生登录：显示欢迎语、当前用户、学生/教师菜单，登出回到主菜单")
    void studentLoginShowsRoleMenuThenLogout() throws Exception {
        String output = runMenu(input("1", "S001", "0", "0"));
        assertTrue(output.contains("登录成功！欢迎您，王小明 [学生]"));
        assertTrue(output.contains("当前用户: 王小明 [学生]"));
        assertTrue(output.contains("=== 学生/教师功能 ==="));
        assertTrue(output.contains("2. 借阅图书"));
        assertTrue(output.contains("3. 归还图书"));
        assertTrue(output.contains("4. 查看我的借阅"));
        assertTrue(output.contains("0. 登出系统"));
        assertFalse(output.contains("=== 管理员功能 ==="));
        assertTrue(output.contains("用户 王小明 已登出！"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("教师登录：角色显示为教师，无借阅时查看我的借阅给出空提示")
    void teacherLoginAndEmptyBorrowedList() throws Exception {
        String output = runMenu(input("1", "T001", "4", "0", "0"));
        assertTrue(output.contains("登录成功！欢迎您，张教授 [教师]"));
        assertTrue(output.contains("当前用户: 张教授 [教师]"));
        assertTrue(output.contains("您当前没有借阅任何图书！"));
        assertTrue(output.contains("用户 张教授 已登出！"));
    }

    @Test
    @DisplayName("学生借阅：列出可借图书、成功借阅并可在我的借阅中查看应还日期")
    void studentBorrowAndViewMyBorrowed() throws Exception {
        String output = runMenu(input("1", "S001", "2", "B001", "4", "0", "0"));
        assertTrue(output.contains("=== 可借阅图书列表 ==="));
        assertTrue(output.contains("请输入要借阅的图书编号（0 取消）: "));
        assertTrue(Pattern.compile("借阅成功！《Java编程思想》应还日期：\\d{4}-\\d{2}-\\d{2}")
                .matcher(output).find());
        assertTrue(output.contains("=== 我的借阅（共 1 本，按应还日期升序） ==="));
        assertTrue(output.contains("ID: B001"));
        assertTrue(output.contains("《Java编程思想》"));
        assertTrue(output.contains(" | 应还日期: "));

        Book book = bookManager.findBookById("B001");
        assertFalse(book.isAvailable());
        assertEquals("S001", book.getBorrowerId());
        assertNotNull(book.getBorrowDate());
        assertNotNull(book.getDueDate());
        assertEquals(1, userManager.findUserById("S001").getBorrowedCount());
    }

    @Test
    @DisplayName("学生借阅参考书被领域规则拒绝，图书仍可借且用户计数不变")
    void studentCannotBorrowReferenceBook() throws Exception {
        String output = runMenu(input("1", "S001", "2", "B004", "0", "0"));
        assertTrue(output.contains("借阅失败：该图书当前不可借阅，或您不满足借阅条件！"));
        Book reference = bookManager.findBookById("B004");
        assertTrue(reference.isAvailable());
        assertNull(reference.getBorrowerId());
        assertEquals(0, userManager.findUserById("S001").getBorrowedCount());
    }

    @Test
    @DisplayName("借阅输入校验：取消、未知编号、空编号分别给出提示，均不改变状态")
    void borrowCancelUnknownAndBlank() throws Exception {
        String output = runMenu(input("1", "S001", "2", "0", "2", "B999", "2", "", "0", "0"));
        assertTrue(output.contains("已取消借阅。"));
        assertTrue(output.contains("借阅失败：未找到该图书！"));
        assertTrue(output.contains("借阅失败：图书编号不能为空！"));
        assertTrue(bookManager.findBookById("B001").isAvailable());
        assertEquals(0, userManager.findUserById("S001").getBorrowedCount());
    }

    @Test
    @DisplayName("学生达到借阅上限后输入图书编号：菜单捕获上限异常并提示，不改变馆藏")
    void borrowAtLimitShowsFailureWithoutChangingState() throws Exception {
        User student = userManager.findUserById("S001");
        for (String id : new String[] {"B001", "B002", "B003", "B006", "B007"}) {
            assertTrue(bookManager.borrowBook(id, student));
        }
        assertEquals(5, student.getBorrowedCount());
        assertFalse(student.canBorrow());

        String output = runMenu(input("1", "S001", "2", "B008", "0", "0"));
        assertTrue(output.contains("=== 可借阅图书列表 ==="));
        assertTrue(output.contains("请输入要借阅的图书编号（0 取消）: "));
        assertTrue(output.contains("借阅失败：您已达到借阅上限，无法继续借阅！"));
        assertFalse(output.contains("借阅成功"));
        assertEquals(5, student.getBorrowedCount());
        assertTrue(bookManager.findBookById("B008").isAvailable());
    }

    @Test
    @DisplayName("学生归还：先列出我的借阅，归还成功后图书与计数复位，再次查看为空")
    void studentReturnFlowAndEmptyList() throws Exception {
        assertTrue(bookManager.borrowBook("B001", userManager.findUserById("S001")));
        String output = runMenu(input("1", "S001", "3", "B001", "4", "0", "0"));
        assertTrue(output.contains("=== 我的借阅（按应还日期升序） ==="));
        assertTrue(output.contains("请输入要归还的图书编号（0 取消）: "));
        assertTrue(output.contains("归还成功！《Java编程思想》已归还。"));
        assertTrue(output.contains("您当前没有借阅任何图书！"));

        Book book = bookManager.findBookById("B001");
        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
        assertNull(book.getBorrowDate());
        assertNull(book.getDueDate());
        assertEquals(0, userManager.findUserById("S001").getBorrowedCount());
    }

    @Test
    @DisplayName("归还输入校验：取消、未知编号、空编号、非本人借阅均给出提示且保持借出")
    void returnCancelUnknownBlankAndNotMine() throws Exception {
        assertTrue(bookManager.borrowBook("B001", userManager.findUserById("S001")));
        String output = runMenu(input("1", "S001", "3", "0", "3", "B999", "3", "", "3", "B004", "0", "0"));
        assertTrue(output.contains("已取消归还。"));
        assertTrue(output.contains("归还失败：未找到该图书！"));
        assertTrue(output.contains("归还失败：图书编号不能为空！"));
        assertTrue(output.contains("归还失败：该书不是您借阅的图书！"));
        Book book = bookManager.findBookById("B001");
        assertFalse(book.isAvailable());
        assertEquals("S001", book.getBorrowerId());
        assertEquals(1, userManager.findUserById("S001").getBorrowedCount());
    }

    @Test
    @DisplayName("无借阅用户选择归还时直接提示为空，不显示归还编号输入框")
    void returnWithNoBorrowedBooksShowsEmptyMessage() throws Exception {
        String output = runMenu(input("1", "S002", "3", "0", "0"));
        assertTrue(output.contains("您当前没有借阅任何图书！"));
        assertFalse(output.contains("请输入要归还的图书编号"));
        assertTrue(output.contains("用户 李小红 已登出！"));
    }

    @Test
    @DisplayName("管理员登录：显示管理员菜单，系统统计同时输出图书统计与用户统计")
    void adminLoginMenuAndSystemStatistics() throws Exception {
        String output = runMenu(input("1", "L001", "3", "0", "0"));
        assertTrue(output.contains("登录成功！欢迎您，管理员 [管理员]"));
        assertTrue(output.contains("当前用户: 管理员 [管理员]"));
        assertTrue(output.contains("=== 管理员功能 ==="));
        assertTrue(output.contains("1. 图书管理"));
        assertTrue(output.contains("2. 用户管理"));
        assertTrue(output.contains("3. 系统统计"));
        assertFalse(output.contains("=== 学生/教师功能 ==="));
        assertTrue(output.contains("=== 系统统计 ==="));
        assertTrue(output.contains("总图书数量: 9"));
        assertTrue(output.contains("可借阅图书: 9"));
        assertTrue(output.contains("已借出图书: 0"));
        assertTrue(output.contains("泛型容器中的图书数量: 9"));
        assertTrue(output.contains("总用户数量: 6"));
        assertTrue(output.contains("学生用户: 3"));
        assertTrue(output.contains("教师用户: 2"));
        assertTrue(output.contains("管理员: 1"));
        assertTrue(output.contains("泛型容器中的用户数量: 6"));
        assertTrue(output.contains("用户 管理员 已登出！"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("管理员可在用户管理子菜单选择 TreeSet 姓名排序演示，原用户列表不受影响")
    void adminTreeSetDemoFromUserManagement() throws Exception {
        String output = runMenu(input("1", "L001", "2", "5", "0", "0", "0"));
        assertTrue(output.contains("5. TreeSet 姓名排序演示"));
        assertTrue(output.contains("=== TreeSet 按姓名排序演示 ==="));
        assertTrue(output.contains("TreeSet 去重后用户数量: 6"));
        assertTrue(output.contains("张教授"));
        assertTrue(output.contains("李小红"));
        assertEquals(6, userManager.getUsers().size(), "TreeSet 演示不应改变原始用户列表");
        assertTrue(output.contains("用户 管理员 已登出！"));
    }

    @Test
    @DisplayName("管理员添加图书成功：各字段、分类与馆藏数量正确，随后返回上级并退出")
    void adminAddBookSuccess() throws Exception {
        String output = runMenu(input("1", "L001", "1", "1",
                "B100", "软件工程", "张老师", "978-7-0000-0000-1", "1", "0", "0", "0"));
        assertTrue(output.contains("--- 添加图书 ---"));
        assertTrue(output.contains("请输入作者（可留空）: "));
        assertTrue(output.contains("请输入ISBN（可留空）: "));
        assertTrue(output.contains("请选择图书分类：1. 教材类  2. 参考书类  3. 小说类  4. 期刊类"));
        assertTrue(output.contains("添加成功！《软件工程》（B100）已加入馆藏。"));

        Book added = bookManager.findBookById("B100");
        assertNotNull(added);
        assertEquals("软件工程", added.getTitle());
        assertEquals("张老师", added.getAuthor());
        assertEquals("978-7-0000-0000-1", added.getISBN());
        assertEquals(BookCategory.TEXTBOOK, added.getCategory());
        assertEquals(10, bookManager.getBookCount());
    }

    @Test
    @DisplayName("管理员添加图书：空书名与非法分类被拒绝，不产生馆藏记录")
    void adminAddBookRejectsBlankTitleAndInvalidCategory() throws Exception {
        String output = runMenu(input("1", "L001", "1", "1",
                "B101", "", "1", "1",
                "B102", "测试书", "作者", "ISBN", "9", "0", "0", "0"));
        assertTrue(output.contains("添加失败：书名不能为空！"));
        assertTrue(output.contains("添加失败：分类编号无效！"));
        assertThrows(BookNotFoundException.class, () -> bookManager.findBookById("B101"));
        assertThrows(BookNotFoundException.class, () -> bookManager.findBookById("B102"));
        assertEquals(9, bookManager.getBookCount());
    }

    @Test
    @DisplayName("管理员添加图书：重复编号被拒绝，原图书信息不被覆盖")
    void adminAddBookRejectsDuplicateId() throws Exception {
        String output = runMenu(input("1", "L001", "1", "1",
                "B001", "重复书", "作者", "ISBN", "1", "0", "0", "0"));
        assertTrue(output.contains("添加失败：图书编号已存在：B001"));
        assertEquals(9, bookManager.getBookCount());
        assertEquals("Java编程思想", bookManager.findBookById("B001").getTitle());
    }

    @Test
    @DisplayName("管理员添加图书：编号输入 0 取消，空编号给出提示，均不新增")
    void adminAddBookCancelAndBlankId() throws Exception {
        String output = runMenu(input("1", "L001", "1", "1", "0", "1", "", "0", "0", "0"));
        assertTrue(output.contains("已取消添加图书。"));
        assertTrue(output.contains("添加失败：图书编号不能为空！"));
        assertEquals(9, bookManager.getBookCount());
    }

    @Test
    @DisplayName("管理员删除图书成功：记录被移除，馆藏数量减一")
    void adminDeleteBookSuccess() throws Exception {
        assertTrue(bookManager.addBook(new Book("B100", "软件工程", "张老师", "ISBN-B100", BookCategory.TEXTBOOK)));
        assertEquals(10, bookManager.getBookCount());
        String output = runMenu(input("1", "L001", "1", "2", "B100", "0", "0", "0"));
        assertTrue(output.contains("请输入要删除的图书编号（0 取消）: "));
        assertTrue(output.contains("删除成功！《软件工程》已从馆藏移除。"));
        assertThrows(BookNotFoundException.class, () -> bookManager.findBookById("B100"));
        assertEquals(9, bookManager.getBookCount());
    }

    @Test
    @DisplayName("管理员删除图书：已借出图书与未知编号被拒绝，馆藏保持不变")
    void adminDeleteBookRejectsBorrowedAndMissing() throws Exception {
        assertTrue(bookManager.borrowBook("B001", userManager.findUserById("S001")));
        String output = runMenu(input("1", "L001", "1", "2", "B001", "2", "B999", "0", "0", "0"));
        assertTrue(output.contains("删除失败：该图书当前已借出或不可删除，请先归还！"));
        assertTrue(output.contains("删除失败：未找到该图书！"));
        Book borrowed = bookManager.findBookById("B001");
        assertNotNull(borrowed);
        assertFalse(borrowed.isAvailable());
        assertThrows(BookNotFoundException.class, () -> bookManager.findBookById("B999"));
        assertEquals(9, bookManager.getBookCount());
    }

    @Test
    @DisplayName("管理员删除图书：编号输入 0 取消，空编号给出提示，均不改变馆藏")
    void adminDeleteBookCancelAndBlankId() throws Exception {
        String output = runMenu(input("1", "L001", "1", "2", "0", "2", "", "0", "0", "0"));
        assertTrue(output.contains("已取消删除图书。"));
        assertTrue(output.contains("删除失败：图书编号不能为空！"));
        assertEquals(9, bookManager.getBookCount());
    }

    @Test
    @DisplayName("管理员添加学生成功：显示所有用户时可见新用户与总数 7")
    void adminAddStudentSuccessAndShowList() throws Exception {
        String output = runMenu(input("1", "L001", "2", "1", "1",
                "S010", "测试学生", "STU010", "3", "0", "0", "0"));
        assertTrue(output.contains("--- 添加用户 ---"));
        assertTrue(output.contains("请选择用户类型：1. 学生  2. 教师  3. 管理员"));
        assertTrue(output.contains("请输入学号: "));
        assertTrue(output.contains("添加成功！用户 测试学生（S010，学生）已加入系统。"));
        assertTrue(output.contains("=== 所有用户列表 ==="));
        assertTrue(output.contains("测试学生"));
        assertTrue(output.contains("共 7 个用户"));

        User added = userManager.findUserById("S010");
        assertInstanceOf(Student.class, added);
        assertEquals("测试学生", added.getName());
        assertEquals("STU010", ((Student) added).getStudentId());
        assertEquals(7, userManager.getUserCount());
    }

    @Test
    @DisplayName("管理员添加教师与管理员成功：类型分支、身份编号与角色显示正确")
    void adminAddTeacherAndLibrarianSuccess() throws Exception {
        String output = runMenu(input("1", "L001", "2", "1", "2",
                "T010", "新教师", "TEA010", "1", "3",
                "L010", "新馆员", "EMP010", "3", "0", "0", "0"));
        assertTrue(output.contains("请输入教师编号: "));
        assertTrue(output.contains("请输入工号: "));
        assertTrue(output.contains("添加成功！用户 新教师（T010，教师）已加入系统。"));
        assertTrue(output.contains("添加成功！用户 新馆员（L010，管理员）已加入系统。"));
        assertTrue(output.contains("=== 所有用户列表 ==="));
        assertTrue(output.contains("新教师"));
        assertTrue(output.contains("新馆员"));

        User teacher = userManager.findUserById("T010");
        assertInstanceOf(Teacher.class, teacher);
        assertEquals("TEA010", ((Teacher) teacher).getTeacherId());
        assertEquals(10, teacher.getBorrowLimit());
        User librarian = userManager.findUserById("L010");
        assertInstanceOf(Librarian.class, librarian);
        assertEquals("EMP010", ((Librarian) librarian).getEmployeeId());
        assertEquals(0, librarian.getBorrowLimit());
        assertEquals(8, userManager.getUserCount());
    }

    @Test
    @DisplayName("管理员添加用户：非法类型、重复编号、空姓名、空学号均被拒绝")
    void adminAddUserRejectsInvalidTypeDuplicateAndBlankFields() throws Exception {
        String output = runMenu(input("1", "L001", "2",
                "1", "9",
                "1", "1", "S001", "重复姓名", "STU999",
                "1", "1", "S020", "",
                "1", "1", "S021", "新同学", "",
                "0", "0", "0"));
        assertTrue(output.contains("添加失败：用户类型编号无效！"));
        assertTrue(output.contains("添加失败：用户编号已存在：S001"));
        assertTrue(output.contains("添加失败：姓名不能为空！"));
        assertTrue(output.contains("添加失败：学号不能为空！"));
        assertEquals(6, userManager.getUserCount());
        assertThrows(UserNotFoundException.class, () -> userManager.findUserById("S020"));
        assertThrows(UserNotFoundException.class, () -> userManager.findUserById("S021"));
        assertEquals("王小明", userManager.findUserById("S001").getName());
    }

    @Test
    @DisplayName("管理员删除用户成功，随后用户统计反映数量变化")
    void adminDeleteUserSuccessAndStatistics() throws Exception {
        assertTrue(userManager.addUser(new Student("S010", "测试学生", "STU010")));
        String output = runMenu(input("1", "L001", "2", "2", "S010", "4", "0", "0", "0"));
        assertTrue(output.contains("删除成功！用户 测试学生（S010）已从系统移除。"));
        assertTrue(output.contains("=== 用户统计信息 ==="));
        assertTrue(output.contains("总用户数量: 6"));
        assertTrue(output.contains("学生用户: 3"));
        assertTrue(output.contains("泛型容器中的用户数量: 6"));
        assertThrows(UserNotFoundException.class, () -> userManager.findUserById("S010"));
        assertEquals(6, userManager.getUserCount());
    }

    @Test
    @DisplayName("管理员不能删除当前登录账户，自己的账户保持不变")
    void adminCannotDeleteSelf() throws Exception {
        String output = runMenu(input("1", "L001", "2", "2", "L001", "0", "0", "0"));
        assertTrue(output.contains("删除失败：不能删除当前登录的管理员账户！"));
        assertNotNull(userManager.findUserById("L001"));
        assertEquals(6, userManager.getUserCount());
    }

    @Test
    @DisplayName("管理员不能删除仍有未归还图书的用户，用户与借阅关系保持不变")
    void adminCannotDeleteBorrowedUser() throws Exception {
        assertTrue(bookManager.borrowBook("B001", userManager.findUserById("S001")));
        String output = runMenu(input("1", "L001", "2", "2", "S001", "0", "0", "0"));
        assertTrue(output.contains("删除失败：该用户仍有未归还的图书，无法删除！"));
        assertNotNull(userManager.findUserById("S001"));
        assertEquals(6, userManager.getUserCount());
        assertFalse(bookManager.findBookById("B001").isAvailable());
    }

    @Test
    @DisplayName("管理员删除用户：取消、未知编号、空编号分别提示，均不改变用户集合")
    void adminDeleteUserCancelMissingAndBlank() throws Exception {
        String output = runMenu(input("1", "L001", "2", "2", "0", "2", "S999", "2", "", "0", "0", "0"));
        assertTrue(output.contains("已取消删除用户。"));
        assertTrue(output.contains("删除失败：未找到该用户！"));
        assertTrue(output.contains("删除失败：用户编号不能为空！"));
        assertEquals(6, userManager.getUserCount());
    }

    @Test
    @DisplayName("学生菜单非法选择提示重新输入，之后仍可正常登出")
    void studentInvalidChoiceThenExit() throws Exception {
        String output = runMenu(input("1", "S001", "9", "0", "0"));
        assertTrue(output.contains("登录成功！欢迎您，王小明 [学生]"));
        assertTrue(output.contains("无效的选择，请重新输入！"));
        assertTrue(output.contains("用户 王小明 已登出！"));
    }

    @Test
    @DisplayName("管理员图书子菜单非法选择提示后继续循环，可返回上级并登出")
    void adminInvalidSubmenuChoiceThenExit() throws Exception {
        String output = runMenu(input("1", "L001", "1", "9", "0", "0", "0"));
        assertTrue(output.contains("=== 图书管理 ==="));
        assertTrue(output.contains("无效的选择！"));
        assertTrue(output.contains("用户 管理员 已登出！"));
    }

    @Test
    @DisplayName("未登录主菜单遇到输入结束：正常结束，不抛异常不退出 JVM")
    void eofAtGuestMenuExitsGracefully() throws Exception {
        String output = runMenu("");
        assertTrue(output.contains("===== 简易图书馆管理系统 ====="));
        assertTrue(output.contains("请选择操作: "));
        assertFalse(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("已登录菜单遇到输入结束：正常结束，不抛异常")
    void eofAtLoggedInMenuExitsGracefully() throws Exception {
        String output = runMenu(input("1", "S001"));
        assertTrue(output.contains("登录成功！欢迎您，王小明 [学生]"));
        assertTrue(output.contains("=== 学生/教师功能 ==="));
        assertFalse(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("借阅流程输入编号时遇到输入结束：返回已登录菜单后优雅结束")
    void eofInsideBorrowFlowReturnsToMenuThenExits() throws Exception {
        String output = runMenu(input("1", "S001", "2"));
        assertTrue(output.contains("=== 可借阅图书列表 ==="));
        assertTrue(output.contains("请输入要借阅的图书编号（0 取消）: "));
        assertTrue(output.contains("=== 学生/教师功能 ==="));
        assertTrue(bookManager.findBookById("B001").isAvailable());
    }
}
