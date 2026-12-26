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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import exception.LibraryException;
import exception.UserNotFoundException;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import util.GenericContainer;

/**
 * UserManager 阶段3集合版测试：List/Map/GenericContainer 同步、Stream 模糊搜索与类型筛选、
 * 更新、格式化、无固定容量增长及可选的 TreeSet 排序演示。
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

    private static Set<String> ids(List<User> users) {
        Set<String> result = new HashSet<>();
        for (User user : users) {
            result.add(user.getId());
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(UserManager manager, String name) throws ReflectiveOperationException {
        Field field = UserManager.class.getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(manager);
    }

    private static void assertStructuresInSync(UserManager manager, int expectedSize) throws ReflectiveOperationException {
        List<User> list = field(manager, "userList");
        Map<String, User> index = field(manager, "userIdIndex");
        GenericContainer<User> container = field(manager, "userContainer");
        assertEquals(expectedSize, list.size(), "userList 大小应同步");
        assertEquals(expectedSize, index.size(), "userIdIndex 大小应同步");
        assertEquals(expectedSize, container.size(), "userContainer 大小应同步");
        for (User user : list) {
            assertSame(user, index.get(user.getId()), "索引应引用同一 User 对象");
            assertTrue(container.getElements().stream().anyMatch(item -> item == user), "泛型容器应包含同一引用");
        }
    }

    @Test
    @DisplayName("构造时加载 6 个示例用户，List/Map/GenericContainer 三结构一致且无固定容量")
    void constructorLoadsSixSampleUsers() throws Exception {
        UserManager manager = new UserManager();
        assertEquals(6, manager.getUserCount());
        assertEquals(6, manager.getUsers().size());
        assertStructuresInSync(manager, 6);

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
    @DisplayName("添加用户：拒绝 null 与重复编号，合法用户追加并同步列表、索引和泛型容器")
    void addUserRejectsNullAndDuplicateAndAddsValid() throws Exception {
        UserManager manager = new UserManager();
        LibraryException nullUser = assertThrows(LibraryException.class, () -> manager.addUser(null));
        assertEquals("用户不能为空", nullUser.getMessage());
        LibraryException duplicate = assertThrows(LibraryException.class,
                () -> manager.addUser(new Student("S001", "重复编号", "STU999")));
        assertTrue(duplicate.getMessage().contains("S001"));
        assertStructuresInSync(manager, 6);
        assertTrue(manager.addUser(new Student("S010", "重复学号无妨", "STU010")),
                "首次添加 S010 应成功");

        User added = new Student("S011", "新同学", "STU011");
        assertTrue(manager.addUser(added));
        assertEquals(8, manager.getUserCount());
        assertSame(added, manager.findUserById("S011"));
        List<User> list = field(manager, "userList");
        assertSame(added, list.get(list.size() - 1), "新用户应追加到列表末尾");
        assertStructuresInSync(manager, 8);
        LibraryException duplicateAfterAdd = assertThrows(LibraryException.class,
                () -> manager.addUser(new Teacher("S011", "重复", "TEA011")));
        assertTrue(duplicateAfterAdd.getMessage().contains("S011"));
        assertEquals(8, manager.getUserCount());
        assertStructuresInSync(manager, 8);
    }

    @Test
    @DisplayName("集合无固定容量：可超过旧的 50 个上限，仍能查找、删除与新增")
    void collectionsGrowBeyondOldFixedCapacity() throws Exception {
        UserManager manager = new UserManager();
        for (int i = 10; i <= 123; i++) {
            assertTrue(manager.addUser(new Student(String.format("S%03d", i), "学生" + i, "STU" + i)),
                    "第 " + i + " 个用户应添加成功");
        }
        assertEquals(120, manager.getUserCount());
        assertStructuresInSync(manager, 120);
        assertNotNull(manager.findUserById("S123"));

        assertTrue(manager.deleteUser("S010"));
        assertEquals(119, manager.getUserCount());
        assertThrows(UserNotFoundException.class, () -> manager.findUserById("S010"));
        assertStructuresInSync(manager, 119);
        assertTrue(manager.addUser(new Student("S124", "扩容后新增", "STU124")));
        assertEquals(120, manager.getUserCount());
        assertStructuresInSync(manager, 120);
        assertNotNull(manager.findUserById("S124"));
    }

    @Test
    @DisplayName("删除用户：同步移除列表、索引、容器元素；编号为空或不存在抛出 UserNotFoundException")
    void deleteUserSyncsStructuresAndHandlesMissing() throws Exception {
        UserManager manager = new UserManager();
        assertThrows(UserNotFoundException.class, () -> manager.deleteUser(null));
        assertThrows(UserNotFoundException.class, () -> manager.deleteUser(""));
        UserNotFoundException missing = assertThrows(UserNotFoundException.class, () -> manager.deleteUser("S999"));
        assertTrue(missing.getMessage().contains("S999"));
        assertStructuresInSync(manager, 6);

        assertTrue(manager.deleteUser("S001"));
        assertEquals(5, manager.getUserCount());
        assertThrows(UserNotFoundException.class, () -> manager.findUserById("S001"));
        List<User> users = manager.getUsers();
        assertEquals("S002", users.get(3).getId());
        assertEquals("S003", users.get(4).getId());
        assertStructuresInSync(manager, 5);
        assertThrows(UserNotFoundException.class, () -> manager.deleteUser("S001"));
        assertStructuresInSync(manager, 5);
    }

    @Test
    @DisplayName("仍有未归还图书的用户不能删除，归还后可删除")
    void deleteUserRejectsBorrowedUser() throws Exception {
        UserManager manager = new UserManager();
        User student = manager.findUserById("S001");
        assertTrue(student.borrowItem());
        assertEquals(1, student.getBorrowedCount());
        assertFalse(manager.deleteUser("S001"));
        assertNotNull(manager.findUserById("S001"));
        assertEquals(6, manager.getUserCount());
        assertStructuresInSync(manager, 6);

        student.returnItem();
        assertEquals(0, student.getBorrowedCount());
        assertTrue(manager.deleteUser("S001"));
        assertThrows(UserNotFoundException.class, () -> manager.findUserById("S001"));
        assertEquals(5, manager.getUserCount());
        assertStructuresInSync(manager, 5);
    }

    @Test
    @DisplayName("按编号查找：不存在、空串或 null 抛出 UserNotFoundException，消息包含原编号")
    void findUserByIdHandlesNullAndUnknown() throws Exception {
        UserManager manager = new UserManager();
        assertTrue(assertThrows(UserNotFoundException.class, () -> manager.findUserById(null))
                .getMessage().contains("null"));
        assertThrows(UserNotFoundException.class, () -> manager.findUserById(""));
        UserNotFoundException missing = assertThrows(UserNotFoundException.class,
                () -> manager.findUserById("S999"));
        assertTrue(missing.getMessage().contains("S999"));
        assertNotNull(manager.findUserById("T002"));
    }

    @Test
    @DisplayName("Stream 模糊搜索：中文子串、去首尾空白、忽略英文大小写，空关键词返回空列表")
    void searchUsersByNameFuzzyAndCaseInsensitive() throws Exception {
        UserManager manager = new UserManager();
        List<User> xiao = manager.searchUsersByName("小");
        assertEquals(3, xiao.size());
        assertEquals(Set.of("S001", "S002", "S003"), ids(xiao));

        List<User> professors = manager.searchUsersByName("教授");
        assertEquals(2, professors.size());
        assertEquals(Set.of("T001", "T002"), ids(professors));

        List<User> li = manager.searchUsersByName(" 李 ");
        assertEquals(2, li.size());
        assertEquals(Set.of("T002", "S002"), ids(li));

        assertTrue(manager.searchUsersByName("不存在").isEmpty());
        assertTrue(manager.searchUsersByName(null).isEmpty());
        assertTrue(manager.searchUsersByName("").isEmpty());
        assertTrue(manager.searchUsersByName("   ").isEmpty());

        assertTrue(manager.addUser(new Student("S010", "Alice", "STU010")));
        List<User> alice = manager.searchUsersByName("alice");
        assertEquals(1, alice.size());
        assertEquals("S010", alice.get(0).getId());
        assertEquals(1, manager.searchUsersByName("ALI").size());
        assertNotSame(alice, manager.searchUsersByName("alice"), "每次搜索应返回新列表");
    }

    @Test
    @DisplayName("Stream 类型筛选：STUDENT/TEACHER/LIBRARIAN，忽略大小写与首尾空白，非法类型返回空列表")
    void getUsersByTypeFilters() throws Exception {
        UserManager manager = new UserManager();
        List<User> students = manager.getUsersByType("STUDENT");
        assertEquals(3, students.size());
        assertEquals(Set.of("S001", "S002", "S003"), ids(students));

        List<User> teachers = manager.getUsersByType("TEACHER");
        assertEquals(2, teachers.size());
        assertEquals(Set.of("T001", "T002"), ids(teachers));

        List<User> librarians = manager.getUsersByType("LIBRARIAN");
        assertEquals(1, librarians.size());
        assertEquals("L001", librarians.get(0).getId());

        assertEquals(3, manager.getUsersByType("student").size());
        assertEquals(2, manager.getUsersByType(" teacher ").size());
        assertTrue(manager.getUsersByType("ADMIN").isEmpty());
        assertTrue(manager.getUsersByType(null).isEmpty());
        assertTrue(manager.getUsersByType("   ").isEmpty());
    }

    @Test
    @DisplayName("更新姓名：存在且合法才成功，空白姓名返回 false，不存在用户抛出 UserNotFoundException")
    void updateUserChangesNameAndValidates() throws Exception {
        UserManager manager = new UserManager();
        assertTrue(manager.updateUser("S001", "  王小明改  "));
        assertEquals("王小明改", manager.findUserById("S001").getName());

        assertFalse(manager.updateUser("S001", null));
        assertFalse(manager.updateUser("S001", ""));
        assertFalse(manager.updateUser("S001", "   "));
        assertEquals("王小明改", manager.findUserById("S001").getName());

        UserNotFoundException missing = assertThrows(UserNotFoundException.class,
                () -> manager.updateUser("S999", "无此人"));
        assertTrue(missing.getMessage().contains("S999"));
        assertThrows(UserNotFoundException.class, () -> manager.updateUser(null, "空编号"));
        assertEquals("王小明改", manager.findUserById("S001").getName(), "失败更新不得改变姓名");
        assertTrue(manager.updateUser("S002", "李小红改"), "合法更新应成功");
        assertEquals("李小红改", manager.findUserById("S002").getName());

        User student = manager.findUserById("S003");
        assertThrows(IllegalArgumentException.class, () -> student.setName(null));
        assertThrows(IllegalArgumentException.class, () -> student.setName("  "));
        assertEquals("赵小刚", student.getName());
    }

    @Test
    @DisplayName("getUsers 返回新列表快照，修改返回列表不影响管理器内部状态")
    void getUsersReturnsDefensiveCopy() throws Exception {
        UserManager manager = new UserManager();
        List<User> copy = manager.getUsers();
        assertEquals(6, copy.size());
        copy.set(0, null);
        copy.clear();
        assertNotNull(manager.findUserById("L001"));
        assertEquals(6, manager.getUsers().size());
        assertNotNull(manager.getUsers().get(0));
        assertNotSame(copy, manager.getUsers());
    }

    @Test
    @DisplayName("displayAllUsers 输出全部用户、中文角色、已借数量与总数")
    void displayAllUsersFormatted() throws Exception {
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
    @DisplayName("displayStatistics 用 Stream 统计各类型数量，并输出泛型容器数量而非容量")
    void displayStatisticsCounts() throws Exception {
        UserManager manager = new UserManager();
        String output = capture(manager::displayStatistics);
        assertTrue(output.contains("=== 用户统计信息 ==="));
        assertTrue(output.contains("总用户数量: 6"));
        assertTrue(output.contains("学生用户: 3"));
        assertTrue(output.contains("教师用户: 2"));
        assertTrue(output.contains("管理员: 1"));
        assertTrue(output.contains("泛型容器中的用户数量: 6"));
        assertFalse(output.contains("可用容量"));

        assertTrue(manager.deleteUser("S001"));
        String afterDelete = capture(manager::displayStatistics);
        assertTrue(afterDelete.contains("总用户数量: 5"));
        assertTrue(afterDelete.contains("学生用户: 2"));
        assertTrue(afterDelete.contains("泛型容器中的用户数量: 5"));
        assertStructuresInSync(manager, 5);
    }

    @Test
    @DisplayName("formatUserInfo 对 null 返回占位文字，正常用户包含角色与借阅计数")
    void formatUserInfoHandlesNull() throws Exception {
        UserManager manager = new UserManager();
        assertEquals("（空记录）", manager.formatUserInfo(null));
        String formatted = manager.formatUserInfo(manager.findUserById("T001"));
        assertTrue(formatted.contains("T001"));
        assertTrue(formatted.contains("张教授"));
        assertTrue(formatted.contains("教师"));
        assertTrue(formatted.contains("0/10"));
    }

    @Test
    @DisplayName("清空全部用户后显示与统计安全，三结构均为空")
    void emptyManagerDisplayAndStatistics() throws Exception {
        UserManager manager = new UserManager();
        for (String id : new String[] {"L001", "T001", "T002", "S001", "S002", "S003"}) {
            assertTrue(manager.deleteUser(id));
        }
        assertEquals(0, manager.getUserCount());
        assertTrue(manager.getUsers().isEmpty());
        assertStructuresInSync(manager, 0);
        String listOutput = capture(manager::displayAllUsers);
        assertTrue(listOutput.contains("当前没有用户"));
        String statsOutput = capture(manager::displayStatistics);
        assertTrue(statsOutput.contains("总用户数量: 0"));
        assertTrue(statsOutput.contains("学生用户: 0"));
        assertTrue(statsOutput.contains("教师用户: 0"));
        assertTrue(statsOutput.contains("管理员: 0"));
        assertTrue(statsOutput.contains("泛型容器中的用户数量: 0"));
        assertFalse(statsOutput.contains("可用容量"));
    }

    @Test
    @DisplayName("可选 TreeSet 演示：按姓名升序、同名去重，不改变原始列表顺序")
    void treeSetDemoSortsAndDeduplicatesWithoutChangingOriginalList() throws Exception {
        UserManager manager = new UserManager();
        assertTrue(manager.addUser(new Student("S010", "Alice", "STU010")));
        assertTrue(manager.addUser(new Student("S011", "Bob", "STU011")));
        assertTrue(manager.addUser(new Student("S012", "同名学生", "STU012")));
        assertTrue(manager.addUser(new Student("S013", "同名学生", "STU013")));
        assertEquals(10, manager.getUserCount());

        String output = capture(manager::demonstrateTreeSet);
        assertTrue(output.contains("=== TreeSet 按姓名排序演示 ==="));
        assertTrue(output.contains("TreeSet 去重后用户数量: 9"));
        int aliceIndex = output.indexOf("Alice");
        int bobIndex = output.indexOf("Bob");
        int zhangIndex = output.indexOf("张教授");
        assertTrue(aliceIndex >= 0 && bobIndex > aliceIndex, "英文姓名应按字典序 Alice 在 Bob 前");
        assertTrue(zhangIndex > bobIndex, "ASCII 姓名应排在中文姓名之前");
        assertEquals(1, countOccurrences(output, "同名学生"), "同名用户在 TreeSet 中只保留一个");
        assertEquals(10, manager.getUserCount(), "演示不得修改原始数据");
        assertEquals("L001", manager.getUsers().get(0).getId(), "演示不得改变原始列表顺序");
        assertTrue(output.contains("S012") || output.contains("S013"), "同名去重保留先加入的同名学生");
    }

    private static int countOccurrences(String text, String target) {
        int count = 0;
        int from = 0;
        while ((from = text.indexOf(target, from)) >= 0) {
            count++;
            from += target.length();
        }
        return count;
    }
}
