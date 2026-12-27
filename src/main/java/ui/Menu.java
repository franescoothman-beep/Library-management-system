package ui;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;
import exception.BookNotAvailableException;
import exception.BookNotFoundException;
import exception.BorrowLimitExceededException;
import exception.LibraryException;
import exception.UserNotFoundException;
import model.Book;
import model.BookCategory;
import model.BorrowRecord;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;
import service.LibraryService;

/**
 * 控制台菜单类：实现未登录主菜单、学生/教师菜单、管理员菜单及其子菜单。
 *
 * <p>本类属于表现层，只依赖业务层 {@link LibraryService} 与领域模型，
 * 不直接访问任何数据管理类。登录阶段按指导书只校验用户编号是否存在；密码认证留待后续阶段。
 * 阶段 6 的日志职责集中在业务层与数据层，本类不直接写日志。
 * 所有输入通过 {@link Scanner} 按行读取，非数字与无效菜单选择均会提示重新输入，
 * 输入流结束时优雅退出，不会出现死循环；借阅列表使用集合的 {@code isEmpty()}/{@code size()} 安全处理。</p>
 */
public class Menu {

    /** getIntInput 在输入流结束时的返回值。 */
    private static final int INPUT_EOF = Integer.MIN_VALUE;

    private final Scanner scanner;
    private final LibraryService libraryService;
    private User currentUser;

    /**
     * 使用业务层与标准输入构造菜单。
     */
    public Menu(LibraryService libraryService) {
        this(libraryService, new Scanner(System.in));
    }

    /**
     * 使用指定 Scanner 构造菜单，便于自动化测试。
     */
    public Menu(LibraryService libraryService, Scanner scanner) {
        this.libraryService = Objects.requireNonNull(libraryService, "业务层服务不能为空");
        this.scanner = Objects.requireNonNull(scanner, "输入扫描器不能为空");
        this.currentUser = null;
    }

    /**
     * 显示主菜单并循环处理输入，直到用户退出或输入流结束。
     */
    public void showMainMenu() {
        boolean running = true;
        while (running) {
            if (currentUser == null) {
                System.out.println("\n===== 简易图书馆管理系统 =====");
                System.out.println("1. 用户登录");
                System.out.println("2. 图书浏览");
                System.out.println("3. 图书搜索");
                System.out.println("0. 退出系统");
            } else {
                System.out.println("\n当前用户: " + currentUser.getName()
                        + " [" + getUserTypeString(currentUser.getUserType()) + "]");
                System.out.println("========================");
                if (currentUser instanceof Librarian) {
                    showLibrarianMenu();
                } else {
                    showNormalUserMenu();
                }
            }
            System.out.print("请选择操作: ");
            int choice = getIntInput();
            if (choice == INPUT_EOF) {
                System.out.println();
                break;
            }
            if (currentUser == null) {
                running = handleMainMenuChoice(choice);
            } else {
                running = handleUserMenuChoice(choice);
            }
        }
    }

    /**
     * 读取整数；非数字时提示并重新读取，输入流结束时返回 INPUT_EOF。
     */
    private int getIntInput() {
        while (true) {
            if (!scanner.hasNextLine()) {
                return INPUT_EOF;
            }
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.print("请输入有效的数字: ");
            }
        }
    }

    /**
     * 读取一行并去除首尾空白；输入流结束返回 null。
     */
    private String readTrimmedLine() {
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }

    /**
     * 管理员菜单。
     */
    private void showLibrarianMenu() {
        System.out.println("=== 管理员功能 ===");
        System.out.println("1. 图书管理");
        System.out.println("2. 用户管理");
        System.out.println("3. 系统统计");
        System.out.println("4. 图书搜索");
        System.out.println("5. 借阅历史查询");
        System.out.println("0. 登出系统");
    }

    /**
     * 普通用户（学生/教师）菜单。
     */
    private void showNormalUserMenu() {
        System.out.println("=== 学生/教师功能 ===");
        System.out.println("1. 浏览全部图书");
        System.out.println("2. 借阅图书");
        System.out.println("3. 归还图书");
        System.out.println("4. 查看我的借阅");
        System.out.println("5. 图书搜索");
        System.out.println("6. 我的借阅历史");
        System.out.println("0. 登出系统");
    }

    /**
     * 处理未登录主菜单选择，返回是否继续主循环。
     */
    private boolean handleMainMenuChoice(int choice) {
        switch (choice) {
            case 1:
                userLogin();
                return true;
            case 2:
                libraryService.displayAllBooks();
                return true;
            case 3:
                searchBooksMenu();
                return true;
            case 0:
                System.out.println("感谢使用图书馆管理系统，再见！");
                return false;
            default:
                System.out.println("无效的选择，请重新输入！");
                return true;
        }
    }

    /**
     * 处理已登录用户菜单选择。
     */
    private boolean handleUserMenuChoice(int choice) {
        if (currentUser instanceof Librarian) {
            handleLibrarianChoice(choice);
        } else {
            handleNormalUserChoice(choice);
        }
        return true;
    }

    /**
     * 管理员功能选择处理。
     */
    private void handleLibrarianChoice(int choice) {
        switch (choice) {
            case 1:
                showBookManagementMenu();
                break;
            case 2:
                showUserManagementMenu();
                break;
            case 3:
                showStatisticsMenu();
                break;
            case 4:
                searchBooksMenu();
                break;
            case 5:
                showAllBorrowHistory();
                break;
            case 0:
                logout();
                break;
            default:
                System.out.println("无效的选择，请重新输入！");
        }
    }

    /**
     * 普通用户（教师/学生）功能选择处理。
     */
    private void handleNormalUserChoice(int choice) {
        switch (choice) {
            case 1:
                libraryService.displayAllBooks();
                break;
            case 2:
                borrowBookMenu();
                break;
            case 3:
                returnBookMenu();
                break;
            case 4:
                showMyBorrowedBooks();
                break;
            case 5:
                searchBooksMenu();
                break;
            case 6:
                showMyBorrowHistory();
                break;
            case 0:
                logout();
                break;
            default:
                System.out.println("无效的选择，请重新输入！");
        }
    }

    /**
     * 用户登录：输入用户 ID，匹配系统内用户后完成登录。
     */
    public void userLogin() {
        System.out.print("请输入用户ID: ");
        String id = readTrimmedLine();
        if (id == null) {
            return;
        }
        if (id.isEmpty()) {
            // 空编号仍交由业务层记录 WARN 日志；界面保留更具体的提示。
            libraryService.login(id);
            System.out.println("登录失败：用户ID不能为空！");
            return;
        }
        User user = libraryService.login(id);
        if (user == null) {
            System.out.println("登录失败：未找到该用户！");
            return;
        }
        currentUser = user;
        System.out.println("登录成功！欢迎您，" + user.getName()
                + " [" + getUserTypeString(user.getUserType()) + "]");
    }

    /**
     * 登出系统，回到未登录主菜单。
     */
    private void logout() {
        if (currentUser == null) {
            return;
        }
        libraryService.logout(currentUser);
        System.out.println("\n用户 " + currentUser.getName() + " 已登出！");
        currentUser = null;
    }

    /**
     * 借阅图书流程菜单：显示可借列表 → 输入编号 → 调用业务层 → 捕获异常并提示结果。
     */
    private void borrowBookMenu() {
        if (currentUser == null) {
            return;
        }
        if (currentUser instanceof Librarian) {
            System.out.println("管理员不能借阅图书！");
            return;
        }
        List<Book> available = libraryService.getAvailableBooks();
        if (available.isEmpty()) {
            System.out.println("当前没有可借阅的图书！");
            return;
        }
        System.out.println("\n=== 可借阅图书列表 ===");
        for (Book book : available) {
            System.out.println(libraryService.formatBookInfo(book));
        }
        System.out.print("请输入要借阅的图书编号（0 取消）: ");
        String bookId = readTrimmedLine();
        if (bookId == null) {
            return;
        }
        if ("0".equals(bookId)) {
            System.out.println("已取消借阅。");
            return;
        }
        if (bookId.isEmpty()) {
            System.out.println("借阅失败：图书编号不能为空！");
            return;
        }
        try {
            Book target = libraryService.findBookById(bookId);
            if (libraryService.borrowBook(bookId, currentUser)) {
                System.out.println("借阅成功！《" + target.getTitle() + "》应还日期："
                        + formatDate(target.getDueDate()));
            } else {
                System.out.println("借阅失败：该图书当前不可借阅，或您不满足借阅条件！");
            }
        } catch (BookNotFoundException e) {
            System.out.println("借阅失败：未找到该图书！");
        } catch (BorrowLimitExceededException e) {
            System.out.println("借阅失败：您已达到借阅上限，无法继续借阅！");
        } catch (BookNotAvailableException e) {
            System.out.println("借阅失败：该图书当前不可借阅，或您不满足借阅条件！");
        } catch (LibraryException e) {
            System.out.println("借阅失败：" + e.getMessage());
        }
    }

    /**
     * 归还图书流程菜单：获取当前用户借阅列表 → 输入编号 → 提示结果。
     */
    private void returnBookMenu() {
        if (currentUser == null) {
            return;
        }
        List<Book> mine = libraryService.getBorrowedBooksByUser(currentUser.getId());
        if (mine.isEmpty()) {
            System.out.println("您当前没有借阅任何图书！");
            return;
        }
        System.out.println("\n=== 我的借阅（按应还日期升序） ===");
        for (Book book : mine) {
            System.out.println(libraryService.formatBookInfo(book) + " | 应还日期: " + formatDate(book.getDueDate()));
        }
        System.out.print("请输入要归还的图书编号（0 取消）: ");
        String bookId = readTrimmedLine();
        if (bookId == null) {
            return;
        }
        if ("0".equals(bookId)) {
            System.out.println("已取消归还。");
            return;
        }
        if (bookId.isEmpty()) {
            System.out.println("归还失败：图书编号不能为空！");
            return;
        }
        try {
            Book target = libraryService.findBookById(bookId);
            if (!currentUser.getId().equals(target.getBorrowerId())) {
                System.out.println("归还失败：该书不是您借阅的图书！");
                return;
            }
            if (libraryService.returnBook(bookId, currentUser)) {
                System.out.println("归还成功！《" + target.getTitle() + "》已归还。");
            } else {
                System.out.println("归还失败：该书当前无法归还！");
            }
        } catch (BookNotFoundException e) {
            System.out.println("归还失败：未找到该图书！");
        }
    }

    /**
     * 显示我的借阅，按应还日期升序。
     */
    private void showMyBorrowedBooks() {
        if (currentUser == null) {
            return;
        }
        List<Book> mine = libraryService.getBorrowedBooksByUser(currentUser.getId());
        if (mine.isEmpty()) {
            System.out.println("您当前没有借阅任何图书！");
            return;
        }
        System.out.println("\n=== 我的借阅（共 " + mine.size() + " 本，按应还日期升序） ===");
        for (Book book : mine) {
            System.out.println(libraryService.formatBookInfo(book) + " | 应还日期: " + formatDate(book.getDueDate()));
        }
    }

    /**
     * 图书搜索：按书名、作者、ISBN、编号或分类关键词查询。
     */
    private void searchBooksMenu() {
        while (true) {
            System.out.print("请输入搜索关键词（编号/书名/作者/ISBN/分类，0 取消）: ");
            String keyword = readTrimmedLine();
            if (keyword == null) {
                return;
            }
            if ("0".equals(keyword)) {
                System.out.println("已取消搜索。");
                return;
            }
            if (keyword.isEmpty()) {
                System.out.println("搜索失败：关键词不能为空，请重新输入！");
                continue;
            }
            List<Book> results = libraryService.searchBooks(keyword);
            if (results.isEmpty()) {
                System.out.println("未找到匹配的图书！");
                return;
            }
            System.out.println("\n=== 搜索结果（共 " + results.size() + " 本） ===");
            for (Book book : results) {
                System.out.println(libraryService.formatBookInfo(book));
            }
            return;
        }
    }

    /**
     * 显示全部借阅历史（管理员）。
     */
    private void showAllBorrowHistory() {
        displayBorrowRecords("全部借阅历史", libraryService.getAllBorrowHistory());
    }

    /**
     * 显示当前用户自己的借阅历史。
     */
    private void showMyBorrowHistory() {
        if (currentUser == null) {
            return;
        }
        displayBorrowRecords("我的借阅历史", libraryService.getBorrowHistoryByUser(currentUser.getId()));
    }

    private void displayBorrowRecords(String title, List<BorrowRecord> records) {
        if (records.isEmpty()) {
            System.out.println("当前没有借阅记录。");
            return;
        }
        System.out.println("\n=== " + title + "（共 " + records.size() + " 条） ===");
        for (BorrowRecord record : records) {
            System.out.println(libraryService.formatBorrowRecord(record));
        }
    }

    /**
     * 图书管理子菜单：添加图书、删除图书、修改图书信息、返回上级。
     */
    private void showBookManagementMenu() {
        while (true) {
            System.out.println("\n=== 图书管理 ===");
            System.out.println("1. 添加图书");
            System.out.println("2. 删除图书");
            System.out.println("3. 修改图书信息");
            System.out.println("0. 返回上级");
            System.out.print("请选择操作: ");
            int choice = getIntInput();
            if (choice == INPUT_EOF) {
                System.out.println();
                return;
            }
            switch (choice) {
                case 1:
                    addBookMenu();
                    break;
                case 2:
                    deleteBookMenu();
                    break;
                case 3:
                    updateBookMenu();
                    break;
                case 0:
                    return;
                default:
                    System.out.println("无效的选择！");
            }
        }
    }

    /**
     * 修改图书信息流程：输入编号后显示当前信息；回车保留原字段，0 在任意一步取消，分类无效时重试。
     */
    private void updateBookMenu() {
        System.out.print("请输入要修改的图书编号（0 取消）: ");
        String id = readTrimmedLine();
        if (id == null) {
            return;
        }
        if ("0".equals(id)) {
            System.out.println("已取消修改图书。");
            return;
        }
        if (id.isEmpty()) {
            System.out.println("修改失败：图书编号不能为空！");
            return;
        }
        try {
            Book book = libraryService.findBookById(id);
            System.out.println("当前信息：" + libraryService.formatBookInfo(book));
            System.out.print("请输入新书名（直接回车保留原书名）: ");
            String title = readTrimmedLine();
            if (title == null) {
                return;
            }
            if ("0".equals(title)) {
                System.out.println("已取消修改图书。");
                return;
            }
            System.out.print("请输入新作者（直接回车保留原作者）: ");
            String author = readTrimmedLine();
            if (author == null) {
                return;
            }
            if ("0".equals(author)) {
                System.out.println("已取消修改图书。");
                return;
            }
            System.out.print("请输入新ISBN（直接回车保留原ISBN）: ");
            String isbn = readTrimmedLine();
            if (isbn == null) {
                return;
            }
            if ("0".equals(isbn)) {
                System.out.println("已取消修改图书。");
                return;
            }
            BookCategory category = book.getCategory();
            while (true) {
                System.out.println("请选择新分类：1. 教材类  2. 参考书类  3. 小说类  4. 期刊类（直接回车保留原分类）");
                System.out.print("请输入分类编号: ");
                String categoryInput = readTrimmedLine();
                if (categoryInput == null) {
                    return;
                }
                if ("0".equals(categoryInput)) {
                    System.out.println("已取消修改图书。");
                    return;
                }
                if (categoryInput.isEmpty()) {
                    break;
                }
                BookCategory selected = null;
                try {
                    selected = categoryFromChoice(Integer.parseInt(categoryInput));
                } catch (NumberFormatException e) {
                    selected = null;
                }
                if (selected == null) {
                    System.out.println("修改失败：分类编号无效，请重新输入（0 取消，直接回车保留原分类）！");
                    continue;
                }
                category = selected;
                break;
            }
            boolean updated = libraryService.updateBook(
                    id,
                    title.isEmpty() ? book.getTitle() : title,
                    author.isEmpty() ? book.getAuthor() : author,
                    isbn.isEmpty() ? book.getISBN() : isbn,
                    category);
            if (updated) {
                System.out.println("修改成功！图书 " + id + " 的信息已更新。");
            } else {
                System.out.println("修改失败：书名不能为空！");
            }
        } catch (BookNotFoundException e) {
            System.out.println("修改失败：未找到该图书！");
        }
    }

    /**
     * 添加图书流程：输入编号、书名、作者、ISBN、分类。
     */
    private void addBookMenu() {
        System.out.println("\n--- 添加图书 ---");
        System.out.print("请输入图书编号（0 取消）: ");
        String id = readTrimmedLine();
        if (id == null) {
            return;
        }
        if ("0".equals(id)) {
            System.out.println("已取消添加图书。");
            return;
        }
        if (id.isEmpty()) {
            System.out.println("添加失败：图书编号不能为空！");
            return;
        }
        System.out.print("请输入书名: ");
        String title = readTrimmedLine();
        if (title == null) {
            return;
        }
        if (title.isEmpty()) {
            System.out.println("添加失败：书名不能为空！");
            return;
        }
        System.out.print("请输入作者（可留空）: ");
        String author = readTrimmedLine();
        if (author == null) {
            return;
        }
        System.out.print("请输入ISBN（可留空）: ");
        String isbn = readTrimmedLine();
        if (isbn == null) {
            return;
        }
        System.out.println("请选择图书分类：1. 教材类  2. 参考书类  3. 小说类  4. 期刊类");
        System.out.print("请输入分类编号: ");
        int categoryChoice = getIntInput();
        if (categoryChoice == INPUT_EOF) {
            System.out.println();
            return;
        }
        BookCategory category = categoryFromChoice(categoryChoice);
        if (category == null) {
            System.out.println("添加失败：分类编号无效！");
            return;
        }
        try {
            Book book = new Book(id, title, author, isbn, category);
            libraryService.addBook(book);
            System.out.println("添加成功！《" + title + "》（" + id + "）已加入馆藏。");
        } catch (IllegalArgumentException | LibraryException e) {
            System.out.println("添加失败：" + e.getMessage());
        }
    }

    /**
     * 将分类编号转换为枚举，无效返回 null。
     */
    private BookCategory categoryFromChoice(int choice) {
        switch (choice) {
            case 1:
                return BookCategory.TEXTBOOK;
            case 2:
                return BookCategory.REFERENCE_BOOK;
            case 3:
                return BookCategory.FICTION;
            case 4:
                return BookCategory.PERIODICAL;
            default:
                return null;
        }
    }

    /**
     * 删除图书流程。
     */
    private void deleteBookMenu() {
        System.out.print("请输入要删除的图书编号（0 取消）: ");
        String id = readTrimmedLine();
        if (id == null) {
            return;
        }
        if ("0".equals(id)) {
            System.out.println("已取消删除图书。");
            return;
        }
        if (id.isEmpty()) {
            System.out.println("删除失败：图书编号不能为空！");
            return;
        }
        try {
            Book book = libraryService.findBookById(id);
            if (libraryService.deleteBook(id)) {
                System.out.println("删除成功！《" + book.getTitle() + "》已从馆藏移除。");
            } else {
                System.out.println("删除失败：该图书当前已借出或不可删除，请先归还！");
            }
        } catch (BookNotFoundException e) {
            System.out.println("删除失败：未找到该图书！");
        }
    }

    /**
     * 用户管理子菜单：添加、删除、显示所有用户、用户统计、TreeSet 排序演示、返回上级。
     */
    private void showUserManagementMenu() {
        while (true) {
            System.out.println("\n=== 用户管理 ===");
            System.out.println("1. 添加用户");
            System.out.println("2. 删除用户");
            System.out.println("3. 显示所有用户");
            System.out.println("4. 用户统计");
            System.out.println("5. TreeSet 姓名排序演示");
            System.out.println("0. 返回上级");
            System.out.print("请选择操作: ");
            int choice = getIntInput();
            if (choice == INPUT_EOF) {
                System.out.println();
                return;
            }
            switch (choice) {
                case 1:
                    addUserMenu();
                    break;
                case 2:
                    deleteUserMenu();
                    break;
                case 3:
                    libraryService.displayAllUsers();
                    break;
                case 4:
                    libraryService.displayUserStatistics();
                    break;
                case 5:
                    libraryService.demonstrateUserTreeSet();
                    break;
                case 0:
                    return;
                default:
                    System.out.println("无效的选择！");
            }
        }
    }

    /**
     * 添加用户流程：选择类型并输入编号、姓名、身份编号。
     */
    private void addUserMenu() {
        System.out.println("\n--- 添加用户 ---");
        System.out.println("请选择用户类型：1. 学生  2. 教师  3. 管理员");
        System.out.print("请输入类型编号（0 取消）: ");
        int typeChoice = getIntInput();
        if (typeChoice == INPUT_EOF) {
            System.out.println();
            return;
        }
        if (typeChoice == 0) {
            System.out.println("已取消添加用户。");
            return;
        }
        if (typeChoice < 1 || typeChoice > 3) {
            System.out.println("添加失败：用户类型编号无效！");
            return;
        }
        System.out.print("请输入用户编号: ");
        String id = readTrimmedLine();
        if (id == null) {
            return;
        }
        if (id.isEmpty()) {
            System.out.println("添加失败：用户编号不能为空！");
            return;
        }
        System.out.print("请输入姓名: ");
        String name = readTrimmedLine();
        if (name == null) {
            return;
        }
        if (name.isEmpty()) {
            System.out.println("添加失败：姓名不能为空！");
            return;
        }
        String extraLabel;
        switch (typeChoice) {
            case 1:
                extraLabel = "学号";
                break;
            case 2:
                extraLabel = "教师编号";
                break;
            default:
                extraLabel = "工号";
                break;
        }
        System.out.print("请输入" + extraLabel + ": ");
        String extraId = readTrimmedLine();
        if (extraId == null) {
            return;
        }
        if (extraId.isEmpty()) {
            System.out.println("添加失败：" + extraLabel + "不能为空！");
            return;
        }
        try {
            User user;
            switch (typeChoice) {
                case 1:
                    user = new Student(id, name, extraId);
                    break;
                case 2:
                    user = new Teacher(id, name, extraId);
                    break;
                default:
                    user = new Librarian(id, name, extraId);
                    break;
            }
            libraryService.addUser(user);
            System.out.println("添加成功！用户 " + name + "（" + id + "，"
                    + getUserTypeString(user.getUserType()) + "）已加入系统。");
        } catch (IllegalArgumentException | LibraryException e) {
            System.out.println("添加失败：" + e.getMessage());
        }
    }

    /**
     * 删除用户流程。
     */
    private void deleteUserMenu() {
        System.out.print("请输入要删除的用户编号（0 取消）: ");
        String id = readTrimmedLine();
        if (id == null) {
            return;
        }
        if ("0".equals(id)) {
            System.out.println("已取消删除用户。");
            return;
        }
        if (id.isEmpty()) {
            System.out.println("删除失败：用户编号不能为空！");
            return;
        }
        try {
            User user = libraryService.findUserById(id);
            if (libraryService.deleteUser(id, currentUser)) {
                System.out.println("删除成功！用户 " + user.getName() + "（" + id + "）已从系统移除。");
            } else if (user == currentUser) {
                // 当前账户保护由业务层判断并记录 WARN 日志，界面只负责提示。
                System.out.println("删除失败：不能删除当前登录的管理员账户！");
            } else {
                System.out.println("删除失败：该用户仍有未归还的图书，无法删除！");
            }
        } catch (UserNotFoundException e) {
            System.out.println("删除失败：未找到该用户！");
        }
    }

    /**
     * 系统统计：图书统计 + 用户统计。
     */
    private void showStatisticsMenu() {
        System.out.println("\n=== 系统统计 ===");
        libraryService.displaySystemStatistics();
    }

    /**
     * 将用户类型字符串转换为中文角色名。
     */
    private String getUserTypeString(String userType) {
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
     * 将日期格式化为 yyyy-MM-dd，null 显示为破折号。
     */
    private String formatDate(Date date) {
        if (date == null) {
            return "—";
        }
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }
}
