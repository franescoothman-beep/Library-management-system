package util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 阶段 6 日志工具测试：日志格式、追加、脱敏换行、开关、写入失败降级。
 */
class SystemLoggerTest {

    @TempDir
    Path tempDir;

    private Path originalPath;
    private boolean originalEnabled;

    @BeforeEach
    void rememberAndRedirect() {
        originalPath = SystemLogger.getLogFile();
        originalEnabled = SystemLogger.isEnabled();
        SystemLogger.setLogFile(tempDir.resolve("logs").resolve("library.log"));
        SystemLogger.setEnabled(true);
    }

    @AfterEach
    void restore() {
        SystemLogger.setLogFile(originalPath);
        SystemLogger.setEnabled(originalEnabled);
    }

    @Test
    @DisplayName("info/warn/error 以 UTF-8 写入结构化行，自动创建父目录")
    void writesStructuredUtf8Lines() throws IOException {
        SystemLogger.info("BORROW", "借阅成功：用户=S001，图书=B001");
        SystemLogger.warn("LOGIN", "登录失败：用户不存在");
        SystemLogger.error("SYSTEM", "模拟错误");

        Path file = tempDir.resolve("logs").resolve("library.log");
        assertTrue(Files.exists(file));
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).matches(
                "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\| INFO \\| BORROW \\| 借阅成功：用户=S001，图书=B001"));
        assertTrue(lines.get(1).contains(" | WARN | LOGIN | 登录失败：用户不存在"));
        assertTrue(lines.get(2).contains(" | ERROR | SYSTEM | 模拟错误"));
        assertEquals(tempDir.resolve("logs").resolve("library.log").toAbsolutePath().normalize(),
                SystemLogger.getLogFile());
    }

    @Test
    @DisplayName("日志采用追加写入，不会覆盖之前的记录")
    void appendsInsteadOfOverwriting() throws IOException {
        SystemLogger.info("SYSTEM", "第一条");
        SystemLogger.info("SYSTEM", "第二条");
        SystemLogger.warn("SYSTEM", "第三条");

        List<String> lines = Files.readAllLines(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).endsWith("第一条"));
        assertTrue(lines.get(1).endsWith("第二条"));
        assertTrue(lines.get(2).endsWith("第三条"));
    }

    @Test
    @DisplayName("消息中的换行被替换为空格，保证一条日志只占一行")
    void sanitizesLineBreaks() throws IOException {
        SystemLogger.warn("LOG\r\nTEST", "第一行\n第二行\r第三行");

        List<String> lines = Files.readAllLines(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains(" | WARN | LOG  TEST | 第一行 第二行 第三行"));
        assertFalse(lines.get(0).contains("\n"));
    }

    @Test
    @DisplayName("关闭日志后不再写入，重新启用后恢复；null 路径被拒绝")
    void canDisableAndReenable() throws IOException {
        SystemLogger.setEnabled(false);
        SystemLogger.info("SYSTEM", "关闭时不应写入");
        assertFalse(Files.exists(SystemLogger.getLogFile()));

        SystemLogger.setEnabled(true);
        SystemLogger.info("SYSTEM", "重新启用");
        List<String> lines = Files.readAllLines(SystemLogger.getLogFile(), StandardCharsets.UTF_8);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).endsWith("重新启用"));
        assertThrows(IllegalArgumentException.class, () -> SystemLogger.setLogFile(null));
    }

    @Test
    @DisplayName("日志路径不可写时只输出简短错误提示，不抛出异常")
    void writeFailureDoesNotThrow() throws IOException {
        Path blockingFile = tempDir.resolve("not-a-directory");
        Files.writeString(blockingFile, "occupied", StandardCharsets.UTF_8);
        SystemLogger.setLogFile(blockingFile.resolve("library.log"));

        ByteArrayOutputStream errors = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        try (PrintStream capture = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            SystemLogger.info("SYSTEM", "写入会失败");
            capture.flush();
        } finally {
            System.setErr(originalErr);
        }
        String message = errors.toString(StandardCharsets.UTF_8);
        assertTrue(message.contains("日志写入失败："));
        assertFalse(message.contains("Exception"));
    }
}
