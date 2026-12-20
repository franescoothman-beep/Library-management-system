package manager;

import java.util.Arrays;
import java.util.Locale;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;

/**
 * 用户管理类：使用固定容量数组保存用户，并提供增删查、模糊搜索、类型筛选、更新与统计功能。
 *
 * <p>指导书要求：内部使用 {@code User[]}，最大容量固定为 50 个用户；
 * 所有访问均通过方法完成，外部不能直接访问数组字段。</p>
 */
public class UserManager {

    /** 用户数组，存储用户信息。 */
    private User[] users;

    /** 当前用户数。 */
    private int userCount;

    /** 系统允许最大用户数。 */
    private final int MAX_USERS = 50;

    /**
     * 构造用户管理器：创建数组并添加指导书给出的示例用户。
     */
    public UserManager() {
        users = new User[MAX_USERS];
        userCount = 0;
        initSampleUsers();
    }

    /**
     * 初始化示例用户：1 个管理员、2 个教师、3 个学生。
     */
    private void initSampleUsers() {
        // 添加管理员
        addUser(new Librarian("L001", "管理员", "EMP001"));
        // 添加教师
        addUser(new Teacher("T001", "张教授", "TEA001"));
        addUser(new Teacher("T002", "李教授", "TEA002"));
        // 添加学生
        addUser(new Student("S001", "王小明", "STU001"));
        addUser(new Student("S002", "李小红", "STU002"));
        addUser(new Student("S003", "赵小刚", "STU003"));
    }

    /**
     * 添加一个用户。
     *
     * @param user 待添加用户
     * @return 添加成功返回 true；用户为 null、数组已满或用户编号重复返回 false
     */
    public boolean addUser(User user) {
        if (user == null || userCount >= MAX_USERS) {
            return false;
        }
        if (findUserById(user.getId()) != null) {
            return false;
        }
        users[userCount] = user;
        userCount++;
        return true;
    }

    /**
     * 根据用户编号删除用户；仍有未归还图书的用户不允许删除。
     *
     * @param userId 用户编号
     * @return 删除成功返回 true；未找到、编号为空或用户仍有借阅返回 false
     */
    public boolean deleteUser(String userId) {
        int index = findUserIndexById(userId);
        if (index == -1) {
            return false;
        }
        if (users[index].getBorrowedCount() > 0) {
            return false;
        }
        for (int i = index; i < userCount - 1; i++) {
            users[i] = users[i + 1];
        }
        users[userCount - 1] = null;
        userCount--;
        return true;
    }

    /**
     * 根据用户编号查找用户。
     *
     * @param userId 用户编号
     * @return 找到返回用户对象；未找到或编号为空返回 null
     */
    public User findUserById(String userId) {
        int index = findUserIndexById(userId);
        return index == -1 ? null : users[index];
    }

    /**
     * 根据用户编号查找数组下标，供本类内部使用。
     */
    private int findUserIndexById(String userId) {
        if (userId == null) {
            return -1;
        }
        for (int i = 0; i < userCount; i++) {
            if (users[i].getId().equals(userId)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 根据姓名模糊搜索用户（忽略大小写，去除关键词首尾空白）。
     *
     * @param name 姓名关键词
     * @return 匹配用户数组；关键词为空或无匹配时返回长度为 0 的数组
     */
    public User[] searchUsersByName(String name) {
        if (name == null) {
            return new User[0];
        }
        String keyword = name.trim().toLowerCase(Locale.ROOT);
        if (keyword.isEmpty()) {
            return new User[0];
        }
        User[] result = new User[userCount];
        int count = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i].getName().toLowerCase(Locale.ROOT).contains(keyword)) {
                result[count++] = users[i];
            }
        }
        return Arrays.copyOf(result, count);
    }

    /**
     * 根据用户类型筛选用户。
     *
     * @param userType 用户类型字符串，如 STUDENT、TEACHER、LIBRARIAN（忽略大小写）
     * @return 匹配用户数组；类型为空或无匹配时返回长度为 0 的数组
     */
    public User[] getUsersByType(String userType) {
        if (userType == null) {
            return new User[0];
        }
        String type = userType.trim();
        if (type.isEmpty()) {
            return new User[0];
        }
        User[] result = new User[userCount];
        int count = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUserType().equalsIgnoreCase(type)) {
                result[count++] = users[i];
            }
        }
        return Arrays.copyOf(result, count);
    }

    /**
     * 根据用户编号更新用户姓名。
     *
     * @param userId 用户编号
     * @param name   新姓名（不能为 null 或空白）
     * @return 更新成功返回 true；用户不存在或新姓名为空返回 false
     */
    public boolean updateUser(String userId, String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        User user = findUserById(userId);
        if (user == null) {
            return false;
        }
        user.setName(name.trim());
        return true;
    }

    /**
     * 控制台格式化输出所有用户信息。
     */
    public void displayAllUsers() {
        if (userCount == 0) {
            System.out.println("当前没有用户");
            return;
        }
        System.out.println("\n=== 所有用户列表 ===");
        for (int i = 0; i < userCount; i++) {
            System.out.println(formatUserInfo(users[i]));
        }
        System.out.println("共 " + userCount + " 个用户");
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
     * 控制台输出用户总量、各类型用户数量、剩余容量统计信息。
     */
    public void displayStatistics() {
        int studentCount = 0;
        int teacherCount = 0;
        int librarianCount = 0;
        for (int i = 0; i < userCount; i++) {
            switch (users[i].getUserType()) {
                case "STUDENT":
                    studentCount++;
                    break;
                case "TEACHER":
                    teacherCount++;
                    break;
                case "LIBRARIAN":
                    librarianCount++;
                    break;
                default:
                    break;
            }
        }
        System.out.println("\n=== 用户统计信息 ===");
        System.out.println("总用户数量: " + userCount);
        System.out.println("学生用户: " + studentCount);
        System.out.println("教师用户: " + teacherCount);
        System.out.println("管理员: " + librarianCount);
        System.out.println("可用容量: " + (MAX_USERS - userCount));
    }

    /**
     * 返回当前用户数组的副本（长度为 userCount），修改返回数组不影响管理器内部状态。
     */
    public User[] getUsers() {
        return Arrays.copyOf(users, userCount);
    }

    /**
     * 返回当前用户总数量。
     */
    public int getUserCount() {
        return userCount;
    }

    /**
     * 返回用户数组最大容量（固定 50）。
     */
    public int getMaxUsers() {
        return MAX_USERS;
    }
}
