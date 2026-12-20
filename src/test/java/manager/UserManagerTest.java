package manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * UserManager 数组管理、模糊搜索、类型筛选、更新、格式化与容量边界测试。
 */
class UserManagerTest {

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

    private static Set<String> ids(User[] users) {
        Set<String> result = new HashSet<>();
        for (User user : users) {
            result.add(user.getId());
        }
        return result;
    }

    @Test
    @DisplayName("构造时加载 6 个示例用户：1 管理员、2 教师、3 学生，容量固定 50")
    void constructorLoadsSixSampleUsers() {
        UserManager manager = new UserManager();
        assertEquals(6, manager.getUserCount());
        assertEquals(50, manager.getMaxUsers());
        assertEquals(6, manager.getUsers().length);

        User librarian = manager.findUserById("L001");
        assertNotNull(librarian);
        assertTrue(librarian instanceof Librarian);
        assertEquals("管理员", librarian.getName());
        assertEquals("LIBRARIAN", librarian.getUserType());
        assertEquals(0, librarian.getBorrowLimit());

        User teacher = manager.findUserById("T001");
        assertTrue(teacher instanceof Teacher);
        assertEquals("张教授", teacher.getName());
        assertEquals(10, teacher.getBorrowLimit());
        assertTrue(manager.findUserById("T002") instanceof Teacher);

        User student = manager.findUserById("S001");
        assertTrue(student instanceof Student);
        assertEquals("王小明", student.getName());
        assertEquals(5, student.getBorrowLimit());
        assertTrue(manager.findUserById("S002") instanceof Student);
        assertTrue(manager.findUserById("S003") instanceof Student);
    }

    @Test
    @DisplayName("添加用户：拒绝 null 与重复编号，合法用户追加成功")
    void addUserRejectsNullAndDuplicateAndAddsValid() {
        UserManager manager = new UserManager();
        assertFalse(manager.addUser(null));
        assertFalse(manager.addUser(new Student("S001", "重复编号", "STU999")));
        assertTrue(manager.addUser(new Student("S010", "重复学号无妨", "STU010")),
                "首次添加 S010 应成功");

        User added = new Student("S011", "新同学", "STU011");
        assertTrue(manager.addUser(added));
        assertEquals(8, manager.getUserCount());
        assertTrue(added == manager.findUserById("S011"));
        assertFalse(manager.addUser(new Teacher("S011", "重复", "TEA011")));
        assertEquals(8, manager.getUserCount());
    }

    @Test
    @DisplayName("用户数组容量边界：满 50 个后拒绝新增，删除一个后释放位置")
    void arrayCapacityIsFiftyAndDeleteFreesSlot() {
        UserManager manager = new UserManager();
        for (int i = 10; i <= 53; i++) {
            assertTrue(manager.addUser(new Student(String.format("S%03d", i), "学生" + i, "STU" + i)),
                    "第 " + i + " 个用户应添加成功");
        }
        assertEquals(50, manager.getUserCount());
        assertFalse(manager.addUser(new Student("S099", "超出容量", "STU099")));
        assertEquals(50, manager.getUserCount());

        assertTrue(manager.deleteUser("S010"));
        assertEquals(49, manager.getUserCount());
        assertNull(manager.findUserById("S010"));
        assertTrue(manager.addUser(new Student("S099", "补位成功", "STU099")));
        assertEquals(50, manager.getUserCount());
        assertNotNull(manager.findUserById("S099"));
    }

    @Test
    @DisplayName("删除用户：后续元素前移，编号为空或不存在返回 false")
    void deleteUserShiftsArrayAndHandlesMissing() {
        UserManager manager = new UserManager();
        assertFalse(manager.deleteUser(null));
        assertFalse(manager.deleteUser(""));
        assertFalse(manager.deleteUser("S999"));

        assertTrue(manager.deleteUser("S001"));
        assertEquals(5, manager.getUserCount());
        assertNull(manager.findUserById("S001"));
        User[] users = manager.getUsers();
        assertEquals("S002", users[3].getId());
        assertEquals("S003", users[4].getId());
        assertFalse(manager.deleteUser("S001"));
    }

    @Test
    @DisplayName("仍有未归还图书的用户不能删除，归还后可删除")
    void deleteUserRejectsBorrowedUser() {
        UserManager manager = new UserManager();
        User student = manager.findUserById("S001");
        assertTrue(student.borrowItem());
        assertEquals(1, student.getBorrowedCount());
        assertFalse(manager.deleteUser("S001"));
        assertNotNull(manager.findUserById("S001"));
        assertEquals(6, manager.getUserCount());

        student.returnItem();
        assertEquals(0, student.getBorrowedCount());
        assertTrue(manager.deleteUser("S001"));
        assertNull(manager.findUserById("S001"));
        assertEquals(5, manager.getUserCount());
    }

    @Test
    @DisplayName("按编号查找：不存在或 null 返回 null")
    void findUserByIdHandlesNullAndUnknown() {
        UserManager manager = new UserManager();
        assertNull(manager.findUserById(null));
        assertNull(manager.findUserById(""));
        assertNull(manager.findUserById("S999"));
        assertNotNull(manager.findUserById("T002"));
    }

    @Test
    @DisplayName("按姓名模糊搜索：中文子串、去首尾空白、忽略英文大小写，空关键词返回空数组")
    void searchUsersByNameFuzzyAndCaseInsensitive() {
        UserManager manager = new UserManager();
        User[] xiao = manager.searchUsersByName("小");
        assertEquals(3, xiao.length);
        assertEquals(Set.of("S001", "S002", "S003"), ids(xiao));

        User[] professors = manager.searchUsersByName("教授");
        assertEquals(2, professors.length);
        assertEquals(Set.of("T001", "T002"), ids(professors));

        User[] li = manager.searchUsersByName(" 李 ");
        assertEquals(2, li.length);
        assertEquals(Set.of("T002", "S002"), ids(li));

        assertEquals(0, manager.searchUsersByName("不存在").length);
        assertEquals(0, manager.searchUsersByName(null).length);
        assertEquals(0, manager.searchUsersByName("").length);
        assertEquals(0, manager.searchUsersByName("   ").length);

        assertTrue(manager.addUser(new Student("S010", "Alice", "STU010")));
        User[] alice = manager.searchUsersByName("alice");
        assertEquals(1, alice.length);
        assertEquals("S010", alice[0].getId());
        assertEquals(1, manager.searchUsersByName("ALI").length);
    }

    @Test
    @DisplayName("按类型筛选：STUDENT/TEACHER/LIBRARIAN，忽略大小写与首尾空白，非法类型返回空数组")
    void getUsersByTypeFilters() {
        UserManager manager = new UserManager();
        User[] students = manager.getUsersByType("STUDENT");
        assertEquals(3, students.length);
        assertEquals(Set.of("S001", "S002", "S003"), ids(students));

        User[] teachers = manager.getUsersByType("TEACHER");
        assertEquals(2, teachers.length);
        assertEquals(Set.of("T001", "T002"), ids(teachers));

        User[] librarians = manager.getUsersByType("LIBRARIAN");
        assertEquals(1, librarians.length);
        assertEquals("L001", librarians[0].getId());

        assertEquals(3, manager.getUsersByType("student").length);
        assertEquals(2, manager.getUsersByType(" teacher ").length);
        assertEquals(0, manager.getUsersByType("ADMIN").length);
        assertEquals(0, manager.getUsersByType(null).length);
        assertEquals(0, manager.getUsersByType("   ").length);
    }

    @Test
    @DisplayName("更新姓名：存在且合法才成功，空白姓名或不存在用户返回 false")
    void updateUserChangesNameAndValidates() {
        UserManager manager = new UserManager();
        assertTrue(manager.updateUser("S001", "  王小明改  "));
        assertEquals("王小明改", manager.findUserById("S001").getName());

        assertFalse(manager.updateUser("S001", null));
        assertFalse(manager.updateUser("S001", ""));
        assertFalse(manager.updateUser("S001", "   "));
        assertEquals("王小明改", manager.findUserById("S001").getName());

        assertFalse(manager.updateUser("S999", "无此人"));
        assertFalse(manager.updateUser(null, "空编号"));
        assertTrue(manager.updateUser("S002", "李小红改"), "合法更新应成功");
        assertEquals("李小红改", manager.findUserById("S002").getName());

        User student = manager.findUserById("S003");
        assertThrows(IllegalArgumentException.class, () -> student.setName(null));
        assertThrows(IllegalArgumentException.class, () -> student.setName("  "));
        assertEquals("赵小刚", student.getName());
    }

    @Test
    @DisplayName("getUsers 返回副本，修改返回数组不影响管理器内部状态")
    void getUsersReturnsDefensiveCopy() {
        UserManager manager = new UserManager();
        User[] copy = manager.getUsers();
        assertEquals(6, copy.length);
        copy[0] = null;
        copy[1] = null;
        assertNotNull(manager.findUserById("L001"));
        assertEquals(6, manager.getUsers().length);
        assertNotNull(manager.getUsers()[0]);
    }

    @Test
    @DisplayName("displayAllUsers 输出全部用户、中文角色、已借数量与总数")
    void displayAllUsersFormatted() {
        UserManager manager = new UserManager();
        User student = manager.findUserById("S001");
        assertTrue(student.borrowItem());
        String output = capture(manager::displayAllUsers);
        assertTrue(output.contains("=== 所有用户列表 ==="));
        assertTrue(output.contains("ID: L001"));
        assertTrue(output.contains("管理员"));
        assertTrue(output.contains("张教授"));
        assertTrue(output.contains("教师"));
        assertTrue(output.contains("王小明"));
        assertTrue(output.contains("学生"));
        assertTrue(output.contains("已借数量: 1/5"));
        assertTrue(output.contains("已借数量: 0/10"));
        assertTrue(output.contains("共 6 个用户"));
    }

    @Test
    @DisplayName("displayStatistics 输出总量、各类型数量与剩余容量")
    void displayStatisticsCounts() {
        UserManager manager = new UserManager();
        String output = capture(manager::displayStatistics);
        assertTrue(output.contains("=== 用户统计信息 ==="));
        assertTrue(output.contains("总用户数量: 6"));
        assertTrue(output.contains("学生用户: 3"));
        assertTrue(output.contains("教师用户: 2"));
        assertTrue(output.contains("管理员: 1"));
        assertTrue(output.contains("可用容量: 44"));

        assertTrue(manager.deleteUser("S001"));
        String afterDelete = capture(manager::displayStatistics);
        assertTrue(afterDelete.contains("总用户数量: 5"));
        assertTrue(afterDelete.contains("学生用户: 2"));
        assertTrue(afterDelete.contains("可用容量: 45"));
    }

    @Test
    @DisplayName("formatUserInfo 对 null 返回占位文字，正常用户包含角色与借阅计数")
    void formatUserInfoHandlesNull() {
        UserManager manager = new UserManager();
        assertEquals("（空记录）", manager.formatUserInfo(null));
        String formatted = manager.formatUserInfo(manager.findUserById("T001"));
        assertTrue(formatted.contains("T001"));
        assertTrue(formatted.contains("张教授"));
        assertTrue(formatted.contains("教师"));
        assertTrue(formatted.contains("0/10"));
    }

    @Test
    @DisplayName("清空全部用户后显示与统计不越界，容量恢复为 50")
    void emptyManagerDisplayAndStatistics() {
        UserManager manager = new UserManager();
        for (String id : new String[] {"L001", "T001", "T002", "S001", "S002", "S003"}) {
            assertTrue(manager.deleteUser(id));
        }
        assertEquals(0, manager.getUserCount());
        assertEquals(0, manager.getUsers().length);
        String listOutput = capture(manager::displayAllUsers);
        assertTrue(listOutput.contains("当前没有用户"));
        String statsOutput = capture(manager::displayStatistics);
        assertTrue(statsOutput.contains("总用户数量: 0"));
        assertTrue(statsOutput.contains("学生用户: 0"));
        assertTrue(statsOutput.contains("教师用户: 0"));
        assertTrue(statsOutput.contains("管理员: 0"));
        assertTrue(statsOutput.contains("可用容量: 50"));
    }
}
