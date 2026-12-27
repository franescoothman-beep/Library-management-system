package service;

import java.util.List;
import java.util.Objects;
import exception.BookNotAvailableException;
import exception.BookNotFoundException;
import exception.BorrowLimitExceededException;
import exception.LibraryException;
import exception.UserNotFoundException;
import manager.BookManager;
import manager.UserManager;
import model.Book;
import model.BookCategory;
import model.BorrowRecord;
import model.Librarian;
import model.User;
import util.SystemLogger;

/**
 * 业务层：协调图书、用户两个集合管理类，完成登录、借阅、归还、维护与统计等用例。
 *
 * <p>轻量三层中的职责划分：表现层（{@code ui.Menu}/{@code app.LibrarySystem}）
 * 只调用本类；本类负责跨实体的业务校验并委托数据层；
 * 数据层（{@link BookManager}/{@link UserManager}）以 {@code List}/{@code Map} 管理数据，并用受检异常报告业务失败；
 * {@code model} 中的实体承担借期、罚款、借阅上限等领域规则。</p>
 *
 * <p>本类不直接访问任何集合字段，只通过管理类的公有方法完成操作。</p>
 */
public class LibraryService {

    private final BookManager bookManager;
    private final UserManager userManager;

    /**
     * 使用默认的图书、用户集合管理类构造业务层，自动加载示例数据。
     */
    public LibraryService() {
        this(new BookManager(), new UserManager());
    }

    /**
     * 注入数据层管理类，便于测试与后续替换存储实现。
     *
     * @param bookManager 图书集合管理类
     * @param userManager 用户集合管理类
     */
    public LibraryService(BookManager bookManager, UserManager userManager) {
        this.bookManager = Objects.requireNonNull(bookManager, "图书管理器不能为空");
        this.userManager = Objects.requireNonNull(userManager, "用户管理器不能为空");
    }

    // ------------------------------------------------------------------
    // 登录与查询
    // ------------------------------------------------------------------

    /**
     * 按用户编号登录（本阶段指导书只要求用户编号，不含密码校验）。
     *
     * @param userId 用户编号，可带首尾空白
     * @return 找到的用户；编号为空或不存在返回 null（由本方法转换为登录失败结果）
     */
    public User login(String userId) {
        if (userId == null) {
            SystemLogger.warn("LOGIN", "登录失败：用户ID为空");
            return null;
        }
        String id = userId.trim();
        if (id.isEmpty()) {
            SystemLogger.warn("LOGIN", "登录失败：用户ID为空");
            return null;
        }
        try {
            User user = userManager.findUserById(id);
            SystemLogger.info("LOGIN", "登录成功：用户ID=" + user.getId()
                    + "，姓名=" + user.getName() + "，角色=" + user.getUserType());
            return user;
        } catch (UserNotFoundException e) {
            SystemLogger.warn("LOGIN", "登录失败：用户不存在，用户ID=" + id);
            return null;
        }
    }

    /**
     * 记录用户登出事件；由表现层在清除当前用户前调用。
     */
    public void logout(User user) {
        if (user == null) {
            return;
        }
        SystemLogger.info("LOGOUT", "用户登出：用户ID=" + user.getId()
                + "，姓名=" + user.getName() + "，角色=" + user.getUserType());
    }

    /**
     * 按编号查找图书。
     *
     * @throws BookNotFoundException 图书不存在时抛出
     */
    public Book findBookById(String bookId) throws BookNotFoundException {
        return bookManager.findBookById(bookId);
    }

    /**
     * 按编号查找用户。
     *
     * @throws UserNotFoundException 用户不存在时抛出
     */
    public User findUserById(String userId) throws UserNotFoundException {
        return userManager.findUserById(userId);
    }

    /**
     * 返回所有可借阅图书的新列表。
     */
    public List<Book> getAvailableBooks() {
        return bookManager.getAvailableBooks();
    }

    /**
     * 返回所有已借出图书的新列表。
     */
    public List<Book> getBorrowedBooks() {
        return bookManager.getBorrowedBooks();
    }

    /**
     * 返回指定用户借阅的图书，按应还日期升序。
     */
    public List<Book> getBorrowedBooksByUser(String userId) {
        return bookManager.getBooksBorrowedByUser(userId);
    }

    /**
     * 按关键词搜索图书（编号、书名、作者、ISBN 或分类），忽略大小写。
     */
    public List<Book> searchBooks(String keyword) {
        return bookManager.searchBooks(keyword);
    }

    /**
     * 返回全部借阅历史，最新记录在前。
     */
    public List<BorrowRecord> getAllBorrowHistory() {
        return bookManager.getBorrowHistory();
    }

    /**
     * 返回指定用户的借阅历史，最新记录在前。
     */
    public List<BorrowRecord> getBorrowHistoryByUser(String userId) {
        return bookManager.getBorrowHistoryByUser(userId);
    }

    /**
     * 当前图书总数。
     */
    public int getBookCount() {
        return bookManager.getBookCount();
    }

    /**
     * 当前用户总数。
     */
    public int getUserCount() {
        return userManager.getUserCount();
    }

    // ------------------------------------------------------------------
    // 借阅与归还
    // ------------------------------------------------------------------

    /**
     * 借阅图书：业务层先校验借阅人资格，再委托数据层与领域模型完成借阅。
     *
     * @param bookId 图书编号
     * @param user   借阅用户
     * @return 借阅成功返回 true；用户为空或为管理员时返回 false
     * @throws BookNotFoundException         图书不存在时抛出
     * @throws BookNotAvailableException    图书已借出、用户不满足借阅条件时抛出
     * @throws BorrowLimitExceededException 用户达到借阅上限时抛出
     */
    public boolean borrowBook(String bookId, User user)
            throws BookNotFoundException, BookNotAvailableException, BorrowLimitExceededException {
        if (user == null) {
            SystemLogger.warn("BORROW", "借阅失败：借阅用户为空，图书ID="
                    + (bookId == null || bookId.isBlank() ? "（空）" : bookId));
            return false;
        }
        if (user instanceof Librarian) {
            SystemLogger.warn("BORROW", "借阅失败：管理员不能借阅，用户ID=" + user.getId()
                    + "，图书ID=" + (bookId == null || bookId.isBlank() ? "（空）" : bookId));
            return false;
        }
        return bookManager.borrowBook(bookId, user);
    }

    /**
     * 归还图书：只允许借阅人本人归还自己借出的图书。
     *
     * @param bookId 图书编号
     * @param user   执行归还的用户
     * @return 归还成功返回 true；用户为空、不是该用户借出的或当前无法归还返回 false
     * @throws BookNotFoundException 图书不存在时抛出
     */
    public boolean returnBook(String bookId, User user) throws BookNotFoundException {
        if (user == null) {
            SystemLogger.warn("RETURN", "归还失败：归还用户为空，图书ID="
                    + (bookId == null || bookId.isBlank() ? "（空）" : bookId));
            return false;
        }
        Book book;
        try {
            book = bookManager.findBookById(bookId);
        } catch (BookNotFoundException e) {
            SystemLogger.warn("RETURN", "归还失败：图书不存在，图书ID="
                    + (bookId == null || bookId.isBlank() ? "（空）" : bookId));
            throw e;
        }
        if (!user.getId().equals(book.getBorrowerId())) {
            SystemLogger.warn("RETURN", "归还失败：不是借阅人本人，用户ID=" + user.getId()
                    + "，图书ID=" + book.getId());
            return false;
        }
        return bookManager.returnBook(bookId);
    }

    // ------------------------------------------------------------------
    // 图书维护
    // ------------------------------------------------------------------

    /**
     * 添加图书，重复编号与空值校验由数据层负责；集合不设固定容量。
     *
     * @throws LibraryException 图书为空或编号重复时抛出
     */
    public boolean addBook(Book book) throws LibraryException {
        return bookManager.addBook(book);
    }

    /**
     * 删除图书；已借出的图书由数据层拒绝删除。
     *
     * @throws BookNotFoundException 图书不存在时抛出
     */
    public boolean deleteBook(String bookId) throws BookNotFoundException {
        return bookManager.deleteBook(bookId);
    }

    /**
     * 修改图书基础信息（书名、作者、ISBN、分类），由数据层校验并记录日志。
     *
     * @throws BookNotFoundException 图书不存在时抛出
     */
    public boolean updateBook(String bookId, String title, String author, String isbn, BookCategory category)
            throws BookNotFoundException {
        return bookManager.updateBook(bookId, title, author, isbn, category);
    }

    // ------------------------------------------------------------------
    // 用户维护与检索
    // ------------------------------------------------------------------

    /**
     * 添加用户，重复编号与空值校验由数据层负责；集合不设固定容量。
     *
     * @throws LibraryException 用户为空或编号重复时抛出
     */
    public boolean addUser(User user) throws LibraryException {
        return userManager.addUser(user);
    }

    /**
     * 删除用户：业务层禁止管理员删除当前登录账户，数据层禁止删除仍有借阅的用户。
     *
     * @param userId   待删除用户编号
     * @param operator 当前登录的操作人
     * @return 删除成功返回 true；待删除编号为空、操作人为空、删除自己或用户仍有借阅时返回 false
     * @throws UserNotFoundException 用户不存在时抛出
     */
    public boolean deleteUser(String userId, User operator) throws UserNotFoundException {
        if (userId == null || operator == null) {
            return false;
        }
        if (userId.equals(operator.getId())) {
            SystemLogger.warn("USER_DELETE", "删除用户失败：不能删除当前登录的管理员账户，用户ID=" + userId);
            return false;
        }
        return userManager.deleteUser(userId);
    }

    /**
     * 按编号更新用户姓名，校验由数据层完成。
     *
     * @throws UserNotFoundException 用户不存在时抛出
     */
    public boolean updateUser(String userId, String name) throws UserNotFoundException {
        return userManager.updateUser(userId, name);
    }

    /**
     * 按姓名关键词模糊搜索用户。
     */
    public List<User> searchUsersByName(String name) {
        return userManager.searchUsersByName(name);
    }

    /**
     * 按用户类型筛选用户。
     */
    public List<User> getUsersByType(String userType) {
        return userManager.getUsersByType(userType);
    }

    // ------------------------------------------------------------------
    // 展示与统计
    // ------------------------------------------------------------------

    /**
     * 格式化单本图书信息。
     */
    public String formatBookInfo(Book book) {
        return bookManager.formatBookInfo(book);
    }

    /**
     * 格式化单个用户信息。
     */
    public String formatUserInfo(User user) {
        return userManager.formatUserInfo(user);
    }

    /**
     * 格式化一条借阅历史。
     */
    public String formatBorrowRecord(BorrowRecord record) {
        return bookManager.formatBorrowRecord(record);
    }

    /**
     * 控制台输出所有图书。
     */
    public void displayAllBooks() {
        bookManager.displayAllBooks();
    }

    /**
     * 控制台输出所有用户。
     */
    public void displayAllUsers() {
        userManager.displayAllUsers();
    }

    /**
     * 控制台输出图书统计。
     */
    public void displayBookStatistics() {
        bookManager.displayStatistics();
    }

    /**
     * 控制台输出用户统计。
     */
    public void displayUserStatistics() {
        userManager.displayStatistics();
    }

    /**
     * 控制台输出完整系统统计：图书统计、空行、用户统计。
     */
    public void displaySystemStatistics() {
        bookManager.displayStatistics();
        System.out.println();
        userManager.displayStatistics();
    }

    /**
     * 可选任务：委托用户管理器输出 TreeSet 按姓名排序去重后的用户列表。
     */
    public void demonstrateUserTreeSet() {
        userManager.demonstrateTreeSet();
    }
}
