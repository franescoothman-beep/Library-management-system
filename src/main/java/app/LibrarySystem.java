package app;

import java.util.Objects;
import manager.BookManager;
import manager.UserManager;
import ui.Menu;

/**
 * 系统入口类：初始化 BookManager、UserManager、Menu 实例，启动控制台菜单系统。
 */
public class LibrarySystem {

    private final BookManager bookManager;
    private final UserManager userManager;
    private final Menu menu;

    /**
     * 构造系统：创建图书管理器、用户管理器与菜单系统。
     */
    public LibrarySystem() {
        // 初始化管理器
        bookManager = new BookManager();
        userManager = new UserManager();

        // 创建菜单系统
        menu = new Menu(bookManager, userManager);
    }

    /**
     * 启动系统：输出系统标题、初始化完成提示与当前图书/用户数量，然后进入主菜单。
     */
    public void start() {
        System.out.println("====================================");
        System.out.println("    简易图书馆管理系统实训2");
        System.out.println("====================================");
        System.out.println("系统初始化完成！");
        System.out.println("已加载 " + bookManager.getBookCount() + " 本图书");
        System.out.println("已加载 " + userManager.getUserCount() + " 个用户");
        System.out.println("\n欢迎使用图书馆管理系统！");
        // 显示主菜单
        menu.showMainMenu();
    }

    /**
     * 主方法：程序启动入口。
     */
    public static void main(String[] args) {
        LibrarySystem system = new LibrarySystem();
        system.start();
    }
}
