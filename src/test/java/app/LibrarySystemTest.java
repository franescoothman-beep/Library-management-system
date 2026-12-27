package app;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import util.SystemLogger;

/**
 * LibrarySystem 启动集成测试：通过重定向标准输入输出验证入口类与菜单的衔接。
 */
class LibrarySystemTest {

    private static String runWithInput(String input, Runnable action) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(capture);
            action.run();
            capture.flush();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("start() 输出实训6标题、初始化统计、欢迎语与主菜单，输入 0 正常退出")
    void startWithScriptedExit() throws Exception {
        String output = runWithInput("0\n", () -> new LibrarySystem().start());
        assertTrue(output.contains("===================================="));
        assertTrue(output.contains("    简易图书馆管理系统实训6"));
        assertTrue(output.contains("系统初始化完成！"));
        assertTrue(output.contains("已加载 9 本图书"));
        assertTrue(output.contains("已加载 6 个用户"));
        assertTrue(output.contains("欢迎使用图书馆管理系统！"));
        assertTrue(output.contains("===== 简易图书馆管理系统 ====="));
        assertTrue(output.contains("1. 用户登录"));
        assertTrue(output.contains("2. 图书浏览"));
        assertTrue(output.contains("3. 图书搜索"));
        assertTrue(output.contains("0. 退出系统"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
    }

    @Test
    @DisplayName("main() 使用标准输入完成图书浏览后退出，不调用 System.exit")
    void mainCanRunBrowseFlow() throws Exception {
        String output = runWithInput("2\n0\n", () -> LibrarySystem.main(new String[0]));
        assertTrue(output.contains("系统初始化完成！"));
        assertTrue(output.contains("=== 所有图书列表 ==="));
        assertTrue(output.contains("ID: B001"));
        assertTrue(output.contains("《Java编程思想》"));
        assertTrue(output.contains("共 9 本图书"));
        assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
        assertFalse(output.contains("Exception"));
    }

    @Test
    @DisplayName("start() 在入口记录 SYSTEM 启动与退出日志，日志写入失败时系统仍可运行")
    void startLogsSystemLifecycleAndSurvivesUnwritableLog(@TempDir Path tempDir) throws Exception {
        Path originalPath = SystemLogger.getLogFile();
        boolean originalEnabled = SystemLogger.isEnabled();
        try {
            Path log = tempDir.resolve("logs").resolve("library.log");
            SystemLogger.setLogFile(log);
            SystemLogger.setEnabled(true);
            runWithInput("0\n", () -> new LibrarySystem().start());

            String content = Files.readString(log, StandardCharsets.UTF_8);
            assertTrue(content.contains(" | INFO | SYSTEM | 系统启动：已加载 9 本图书、6 个用户"));
            assertTrue(content.contains(" | INFO | SYSTEM | 退出图书馆管理系统"));
            assertEquals(1, content.lines().filter(line -> line.contains("退出图书馆管理系统")).count(),
                    "退出日志只在入口记录一次");
            int startIndex = content.indexOf("系统启动");
            int exitIndex = content.indexOf("退出图书馆管理系统");
            assertTrue(startIndex >= 0 && exitIndex > startIndex, "启动日志应先于退出日志写入");

            Path blockingFile = tempDir.resolve("blocking");
            Files.writeString(blockingFile, "occupied", StandardCharsets.UTF_8);
            SystemLogger.setLogFile(blockingFile.resolve("library.log"));
            PrintStream originalErr = System.err;
            ByteArrayOutputStream errors = new ByteArrayOutputStream();
            String output;
            try (PrintStream capture = new PrintStream(errors, true, StandardCharsets.UTF_8)) {
                System.setErr(capture);
                output = runWithInput("0\n", () -> new LibrarySystem().start());
                capture.flush();
            } finally {
                System.setErr(originalErr);
            }
            assertTrue(output.contains("感谢使用图书馆管理系统，再见！"));
            assertFalse(output.contains("Exception"));
            assertTrue(errors.toString(StandardCharsets.UTF_8).contains("日志写入失败："));
        } finally {
            SystemLogger.setLogFile(originalPath);
            SystemLogger.setEnabled(originalEnabled);
        }
    }
}
