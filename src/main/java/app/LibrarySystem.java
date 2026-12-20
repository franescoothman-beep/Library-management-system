package app;

import manager.BookManager;
import manager.UserManager;
import service.LibraryService;
import ui.Menu;

/**
 * 系统入口与组合根：装配数据层（数组管理类）、业务层 {@link LibraryService}
 * 与表现层 {@link Menu}，然后启动控制台菜单系统。
 *
 * <p>依赖方向为 {@code app/ui → service → manager → model}；
 * 只有本入口类负责创建具体的数据层与业务层对象，菜单不感知数组管理类。</p>
 */
public class LibrarySystem {

    private final LibraryService libraryService;
    private final Menu menu;

    /**
     * 构造系统：创建数据层、业务层与菜单系统。
     */
    public LibrarySystem() {
        // 组合根：创建数据层（固定容量数组管理类）
        BookManager bookManager = new BookManager();
        UserManager userManager = new UserManager();

        // 业务层依赖数据层；表现层只依赖业务层
        libraryService = new LibraryService(bookManager, userManager);
        menu = new Menu(libraryService);
    }

    /**
     * 启动系统：输出系统标题、初始化完成提示与当前图书/用户数量，然后进入主菜单。
     */
    public void start() {
        System.out.println("====================================");
        System.out.println("    简易图书馆管理系统实训2");
        System.out.println("====================================");
        System.out.println("系统初始化完成！");
        System.out.println("已加载 " + libraryService.getBookCount() + " 本图书");
        System.out.println("已加载 " + libraryService.getUserCount() + " 个用户");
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
