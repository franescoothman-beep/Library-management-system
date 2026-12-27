package manager;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import exception.LibraryException;
import exception.UserNotFoundException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;
import model.Student;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import util.SystemLogger;

/**
 * 阶段 6 用户管理日志测试：增删改成功与失败分支的日志级别、动作和关键内容。
 */
class UserManagerStage6Test {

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

    @Test
    @DisplayName("新增、修改、删除用户的成功与失败均写入对应日志")
    void logsUserCrudOperations() throws Exception {
        UserManager users = quietly(UserManager::new);
        Student student = new Student("S100", "测试学生", "STU100");

        assertTrue(users.addUser(student));
        assertThrows(LibraryException.class, () -> users.addUser(new Student("S100", "重复学生", "STU101")));
        assertTrue(users.updateUser("S100", "新姓名"));
        assertFalse(users.updateUser("S100", "   "));
        assertThrows(UserNotFoundException.class, () -> users.updateUser("S999", "新姓名"));
        assertTrue(users.deleteUser("S100"));
        assertThrows(UserNotFoundException.class, () -> users.deleteUser("S999"));

        String log = Files.readString(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertTrue(log.contains(" | INFO | USER_ADD | 添加用户成功：用户ID=S100，姓名=测试学生，类型=STUDENT"));
        assertTrue(log.contains(" | WARN | USER_ADD | 添加用户失败：用户编号已存在，用户ID=S100"));
        assertTrue(log.contains(" | INFO | USER_UPDATE | 修改用户成功：用户ID=S100，姓名由“测试学生”改为“新姓名”"));
        assertTrue(log.contains(" | WARN | USER_UPDATE | 修改用户失败：姓名为空，用户ID=S100"));
        assertTrue(log.contains(" | WARN | USER_UPDATE | 修改用户失败：用户不存在，用户ID=S999"));
        assertTrue(log.contains(" | INFO | USER_DELETE | 删除用户成功：用户ID=S100，姓名=新姓名"));
        assertTrue(log.contains(" | WARN | USER_DELETE | 删除用户失败：用户不存在，用户ID=S999"));
    }

    @Test
    @DisplayName("删除仍有未归还图书的用户返回 false 并记录警告日志")
    void logsBlockedDelete() throws Exception {
        UserManager users = quietly(UserManager::new);
        BookManager books = quietly(BookManager::new);
        Student student = (Student) users.findUserById("S001");
        assertTrue(books.borrowBook("B001", student));

        assertFalse(users.deleteUser("S001"));
        String log = Files.readString(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertTrue(log.contains(" | WARN | USER_DELETE | 删除用户失败：用户仍有未归还图书，用户ID=S001，未归还数量=1"));
        assertTrue(users.findUserById("S001") != null);
    }
}
