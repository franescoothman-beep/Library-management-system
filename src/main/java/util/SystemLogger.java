package util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 轻量文件日志工具（阶段 6）：以追加方式把关键业务操作写入 UTF-8 文本文件。
 *
 * <p>日志属于横切关注点，不参与业务返回值，也不改变集合状态。写入失败时只向
 * 标准错误输出简短提示，不抛出异常，保证日志故障不会中断图书借阅主流程。
 * 默认文件为 {@code logs/library.log}，可通过系统属性 {@code library.log.file}
 * 或 {@link #setLogFile(Path)} 重定向（测试使用临时目录）。</p>
 */
public final class SystemLogger {

    /** 默认日志路径（相对 JVM 工作目录）。 */
    public static final String DEFAULT_LOG_FILE = "logs/library.log";

    private static final Object WRITE_LOCK = new Object();
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private static volatile Path logFile = resolveDefaultLogFile();
    private static volatile boolean enabled = true;

    private SystemLogger() {
    }

    /**
     * 记录一般业务事件（登录成功、借阅成功、归还成功、维护成功等）。
     */
    public static void info(String action, String message) {
        write("INFO", action, message);
    }

    /**
     * 记录业务拒绝或失败事件（登录失败、重复编号、达到上限等）。
     */
    public static void warn(String action, String message) {
        write("WARN", action, message);
    }

    /**
     * 记录系统级错误事件。
     */
    public static void error(String action, String message) {
        write("ERROR", action, message);
    }

    /**
     * 当前日志文件绝对路径。
     */
    public static Path getLogFile() {
        return logFile;
    }

    /**
     * 重定向日志文件；便于测试把日志写入临时目录。
     *
     * @throws IllegalArgumentException 路径为空时抛出
     */
    public static void setLogFile(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("日志文件路径不能为空");
        }
        logFile = file.toAbsolutePath().normalize();
    }

    /**
     * 恢复默认日志文件：优先系统属性 {@code library.log.file}，否则 {@code logs/library.log}。
     */
    public static void resetLogFile() {
        logFile = resolveDefaultLogFile();
    }

    /**
     * 开关日志写入；关闭时所有日志方法立即返回。
     */
    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /**
     * 当前是否启用日志写入。
     */
    public static boolean isEnabled() {
        return enabled;
    }

    private static Path resolveDefaultLogFile() {
        String configured = System.getProperty("library.log.file");
        if (configured == null || configured.isBlank()) {
            configured = DEFAULT_LOG_FILE;
        }
        return Paths.get(configured).toAbsolutePath().normalize();
    }

    private static void write(String level, String action, String message) {
        if (!enabled) {
            return;
        }
        String line = LocalDateTime.now().format(TIMESTAMP_FORMAT)
                + " | " + level
                + " | " + sanitize(action)
                + " | " + sanitize(message);
        Path target = logFile;
        synchronized (WRITE_LOCK) {
            try {
                Path parent = target.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.writeString(target, line + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException | RuntimeException e) {
                // 日志失败不能影响主业务；只输出简短提示，不打印堆栈。
                System.err.println("日志写入失败：" + e.getMessage());
            }
        }
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('\r', ' ').replace('\n', ' ');
    }
}
