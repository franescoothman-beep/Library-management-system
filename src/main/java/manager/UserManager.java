package manager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import exception.LibraryException;
import exception.UserNotFoundException;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;
import util.GenericContainer;
import util.SystemLogger;

/**
 * 用户管理类（阶段4异常版）：使用 {@link ArrayList} 保存用户、{@link HashMap} 按编号索引，
 * 提供增删查、Stream 模糊搜索与类型筛选、更新、统计，以及可选的 {@link TreeSet} 排序演示；
 * 关键业务失败通过受检异常表达。
 *
 * <p>集合不设固定容量；主数据源 {@code userList} 与索引 {@code userIdIndex}、泛型容器
 * {@code userContainer} 保存同一批用户对象的引用，每次增删同步更新三者。
 * 所有集合字段私有，外部只能通过公有方法访问。</p>
 */
public class UserManager {

    /** 主数据源：按加入顺序保存全部用户。 */
    private final List<User> userList;

    /** 编号索引：用户 ID → User 对象引用，支持 O(1) 查找。 */
    private final Map<String, User> userIdIndex;

    /** 可选泛型容器：与主数据源同步维护，用于演示泛型。 */
    private final GenericContainer<User> userContainer;

    /**
     * 构造用户管理器：初始化集合与索引，并添加指导书给出的示例用户。
     */
    public UserManager() {
        userList = new ArrayList<>();
        userIdIndex = new HashMap<>();
        userContainer = new GenericContainer<>("用户容器");
        initSampleUsers();
    }

    /**
     * 初始化示例用户：1 个管理员、2 个教师、3 个学生；重复调用不会重复添加。
     */
    private void initSampleUsers() {
        User[] samples = {
            new Librarian("L001", "管理员", "EMP001"),
            new Teacher("T001", "张教授", "TEA001"),
            new Teacher("T002", "李教授", "TEA002"),
            new Student("S001", "王小明", "STU001"),
            new Student("S002", "李小红", "STU002"),
            new Student("S003", "赵小刚", "STU003")
        };
        for (User user : samples) {
            if (userIdIndex.containsKey(user.getId())) {
                continue;
            }
            try {
                addUser(user);
            } catch (LibraryException e) {
                throw new IllegalStateException("初始化示例用户失败：" + e.getMessage(), e);
            }
        }
    }

    /**
     * 添加一个用户，并同步列表、编号索引与泛型容器。
     *
     * @param user 待添加用户
     * @return 添加成功返回 true
     * @throws LibraryException 用户为 null 或用户编号重复时抛出
     */
    public boolean addUser(User user) throws LibraryException {
        if (user == null) {
            SystemLogger.warn("USER_ADD", "添加用户失败：用户为空");
            throw new LibraryException("用户不能为空");
        }
        if (userIdIndex.containsKey(user.getId())) {
            SystemLogger.warn("USER_ADD", "添加用户失败：用户编号已存在，用户ID=" + user.getId());
            throw new LibraryException("用户编号已存在：" + user.getId());
        }
        userList.add(user);
        userIdIndex.put(user.getId(), user);
        userContainer.add(user);
        SystemLogger.info("USER_ADD", "添加用户成功：用户ID=" + user.getId()
                + "，姓名=" + user.getName() + "，类型=" + user.getUserType());
        return true;
    }

    /**
     * 根据用户编号删除用户，并同步列表、编号索引与泛型容器；
     * 仍有未归还图书的用户不允许删除。
     *
     * @param userId 用户编号
     * @return 删除成功返回 true；用户仍有借阅时返回 false
     * @throws UserNotFoundException 用户不存在或编号为空时抛出
     */
    public boolean deleteUser(String userId) throws UserNotFoundException {
        User user;
        try {
            user = findUserById(userId);
        } catch (UserNotFoundException e) {
            SystemLogger.warn("USER_DELETE", "删除用户失败：用户不存在，用户ID="
                    + (userId == null || userId.isBlank() ? "（空）" : userId));
            throw e;
        }
        if (user.getBorrowedCount() > 0) {
            SystemLogger.warn("USER_DELETE", "删除用户失败：用户仍有未归还图书，用户ID=" + user.getId()
                    + "，未归还数量=" + user.getBorrowedCount());
            return false;
        }
        userList.remove(user);
        userIdIndex.remove(user.getId());
        userContainer.remove(user);
        SystemLogger.info("USER_DELETE", "删除用户成功：用户ID=" + user.getId() + "，姓名=" + user.getName());
        return true;
    }

    /**
     * 根据用户编号通过 HashMap 快速查找用户。
     *
     * @param userId 用户编号
     * @return 找到的用户对象
     * @throws UserNotFoundException 未找到或编号为空时抛出
     */
    public User findUserById(String userId) throws UserNotFoundException {
        User user = userId == null ? null : userIdIndex.get(userId);
        if (user == null) {
            throw new UserNotFoundException(userId);
        }
        return user;
    }

    /**
     * 根据姓名模糊搜索用户（忽略大小写，去除关键词首尾空白）。
     *
     * @param name 姓名关键词
     * @return 匹配用户的新列表；关键词为空或无匹配时返回空列表
     */
    public List<User> searchUsersByName(String name) {
        if (name == null) {
            return new ArrayList<>();
        }
        String keyword = name.trim().toLowerCase(Locale.ROOT);
        if (keyword.isEmpty()) {
            return new ArrayList<>();
        }
        return userList.stream()
                .filter(user -> user.getName().toLowerCase(Locale.ROOT).contains(keyword))
                .collect(Collectors.toList());
    }

    /**
     * 根据用户类型筛选用户。
     *
     * @param userType 用户类型字符串，如 STUDENT、TEACHER、LIBRARIAN（忽略大小写）
     * @return 匹配用户的新列表；类型为空或无匹配时返回空列表
     */
    public List<User> getUsersByType(String userType) {
        if (userType == null) {
            return new ArrayList<>();
        }
        String type = userType.trim();
        if (type.isEmpty()) {
            return new ArrayList<>();
        }
        return userList.stream()
                .filter(user -> user.getUserType().equalsIgnoreCase(type))
                .collect(Collectors.toList());
    }

    /**
     * 根据用户编号更新用户姓名。
     *
     * @param userId 用户编号
     * @param name   新姓名（不能为 null 或空白）
     * @return 更新成功返回 true；新姓名为 null 或空白时返回 false
     * @throws UserNotFoundException 用户不存在时抛出
     */
    public boolean updateUser(String userId, String name) throws UserNotFoundException {
        if (name == null || name.isBlank()) {
            SystemLogger.warn("USER_UPDATE", "修改用户失败：姓名为空，用户ID=" + userId);
            return false;
        }
        User user;
        try {
            user = findUserById(userId);
        } catch (UserNotFoundException e) {
            SystemLogger.warn("USER_UPDATE", "修改用户失败：用户不存在，用户ID="
                    + (userId == null || userId.isBlank() ? "（空）" : userId));
            throw e;
        }
        String oldName = user.getName();
        user.setName(name.trim());
        SystemLogger.info("USER_UPDATE", "修改用户成功：用户ID=" + user.getId()
                + "，姓名由“" + oldName + "”改为“" + user.getName() + "”");
        return true;
    }

    /**
     * 控制台格式化输出所有用户信息。
     */
    public void displayAllUsers() {
        if (userList.isEmpty()) {
            System.out.println("当前没有用户");
            return;
        }
        System.out.println("\n=== 所有用户列表 ===");
        for (User user : userList) {
            System.out.println(formatUserInfo(user));
        }
        System.out.println("共 " + userList.size() + " 个用户");
    }

    /**
     * 格式化单个用户信息，供列表显示复用。
     *
     * @param user 用户；为 null 时返回占位文字
     */
    public String formatUserInfo(User user) {
        if (user == null) {
            return "（空记录）";
        }
        return String.format("ID: %-6s | 姓名: %-10s | 类型: %-6s | 已借数量: %d/%d",
                user.getId(),
                user.getName(),
                getUserTypeDisplayName(user.getUserType()),
                user.getBorrowedCount(),
                user.getBorrowLimit());
    }

    /**
     * 将用户类型字符串转换为中文显示名称。
     */
    private String getUserTypeDisplayName(String userType) {
        if (userType == null) {
            return "未知";
        }
        switch (userType) {
            case "STUDENT":
                return "学生";
            case "TEACHER":
                return "教师";
            case "LIBRARIAN":
                return "管理员";
            default:
                return "未知";
        }
    }

    /**
     * 控制台输出用户总量、各类型用户数量与泛型容器中的用户数量。
     */
    public void displayStatistics() {
        long studentCount = userList.stream()
                .filter(user -> "STUDENT".equals(user.getUserType()))
                .count();
        long teacherCount = userList.stream()
                .filter(user -> "TEACHER".equals(user.getUserType()))
                .count();
        long librarianCount = userList.stream()
                .filter(user -> "LIBRARIAN".equals(user.getUserType()))
                .count();
        System.out.println("\n=== 用户统计信息 ===");
        System.out.println("总用户数量: " + userList.size());
        System.out.println("学生用户: " + studentCount);
        System.out.println("教师用户: " + teacherCount);
        System.out.println("管理员: " + librarianCount);
        System.out.println("泛型容器中的用户数量: " + userContainer.size());
    }

    /**
     * 返回当前用户列表的快照；修改返回列表不影响管理器内部状态。
     */
    public List<User> getUsers() {
        return new ArrayList<>(userList);
    }

    /**
     * 返回当前用户总数量。
     */
    public int getUserCount() {
        return userList.size();
    }

    /**
     * 可选任务：使用 {@link TreeSet} 按姓名自然顺序（{@link String#compareTo(String)}）
     * 对用户排序并输出去重后的结果。
     *
     * <p>TreeSet 的比较器仅按姓名比较，因此同名用户会被视为重复元素；
     * 本演示不改变 {@code userList} 中的原始顺序与数据。</p>
     */
    public void demonstrateTreeSet() {
        System.out.println("\n=== TreeSet 按姓名排序演示 ===");
        TreeSet<User> sortedUsers = new TreeSet<>(Comparator.comparing(User::getName));
        sortedUsers.addAll(userList);
        int index = 1;
        for (User user : sortedUsers) {
            System.out.println(index++ + ". " + formatUserInfo(user));
        }
        System.out.println("TreeSet 去重后用户数量: " + sortedUsers.size());
    }
}
