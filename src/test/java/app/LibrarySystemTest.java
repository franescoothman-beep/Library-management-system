package app;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
    @DisplayName("start() 输出标题、初始化统计、欢迎语与主菜单，输入 0 正常退出")
    void startWithScriptedExit() throws Exception {
        String output = runWithInput("0\n", () -> new LibrarySystem().start());
        assertTrue(output.contains("===================================="));
        assertTrue(output.contains("    简易图书馆管理系统实训4"));
        assertTrue(output.contains("系统初始化完成！"));
        assertTrue(output.contains("已加载 9 本图书"));
        assertTrue(output.contains("已加载 6 个用户"));
        assertTrue(output.contains("欢迎使用图书馆管理系统！"));
        assertTrue(output.contains("===== 简易图书馆管理系统 ====="));
        assertTrue(output.contains("1. 用户登录"));
        assertTrue(output.contains("2. 图书浏览"));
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
}
