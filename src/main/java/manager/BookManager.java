package manager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import model.Book;
import model.BookCategory;
import model.User;
import util.GenericContainer;

/**
 * 图书管理类（阶段3集合版）：使用 {@link ArrayList} 保存图书、{@link HashMap} 按编号索引，
 * 并提供增删查、借还、Stream 检索排序与统计功能。
 *
 * <p>主数据源是 {@code bookList}，索引 {@code bookIdIndex} 只保存同一批对象的引用；
 * 每次增删都同步更新列表、索引与可选泛型容器，保证三者一致。
 * 所有集合字段均为私有，外部只能通过公有方法访问。</p>
 */
public class BookManager {

    /** 主数据源：按加入顺序保存全部图书。 */
    private final List<Book> bookList;

    /** 编号索引：图书 ID → Book 对象引用，支持 O(1) 查找。 */
    private final Map<String, Book> bookIdIndex;

    /** 可选泛型容器：与主数据源同步维护，用于演示泛型。 */
    private final GenericContainer<Book> bookContainer;

    /**
     * 构造图书管理器：初始化集合与索引，并批量添加示例图书。
     */
    public BookManager() {
        bookList = new ArrayList<>();
        bookIdIndex = new HashMap<>();
        bookContainer = new GenericContainer<>("图书容器");
        initSampleBooks();
    }

    /**
     * 初始化：批量添加指导书给出的 9 本示例图书。
     *
     * <p>重复调用不会产生重复记录（由 {@link #addBook(Book)} 的编号唯一性校验保证）。</p>
     */
    public void initSampleBooks() {
        System.out.println("------批量添加一些示例图书------");
        addBook(new Book("B001", "Java编程思想", "Bruce Eckel", "978-7-111-21382-6", BookCategory.TEXTBOOK));
        addBook(new Book("B002", "算法导论", "Erich Gamma", "978-7-111-07575-2", BookCategory.TEXTBOOK));
        addBook(new Book("B003", "代码大全", "Steve McConnell", "978-7-111-18777-6", BookCategory.TEXTBOOK));
        addBook(new Book("B004", "JavaEE", "Steve McConnell", "978-7-111-15847-2", BookCategory.REFERENCE_BOOK));
        addBook(new Book("B005", "设计模式", "Erich Gamma", "978-7-111-12575-8", BookCategory.REFERENCE_BOOK));
        addBook(new Book("B006", "三体", "刘慈欣", "978-7-5366-9293-0", BookCategory.FICTION));
        addBook(new Book("B007", "兄弟", "余华", "978-7-5063-8649-8", BookCategory.FICTION));
        addBook(new Book("B008", "计算机科学", "计算机科学杂志社", "1002-137X", BookCategory.PERIODICAL));
        addBook(new Book("B009", "昭通学院学报", "昭通学院出版社", "1005-1805", BookCategory.PERIODICAL));
    }

    /**
     * 添加一本图书，并同步列表、编号索引与泛型容器。
     *
     * @param book 待添加图书
     * @return 添加成功返回 true；图书为 null 或图书编号重复返回 false
     */
    public boolean addBook(Book book) {
        if (book == null || findBookById(book.getId()) != null) {
            return false;
        }
        bookList.add(book);
        bookIdIndex.put(book.getId(), book);
        bookContainer.add(book);
        return true;
    }

    /**
     * 根据图书编号删除图书，并同步列表、编号索引与泛型容器。
     * 已借出（或不可借）的图书不允许删除，需先归还。
     *
     * @param bookId 图书编号
     * @return 删除成功返回 true；未找到、编号为空或图书当前不可删除返回 false
     */
    public boolean deleteBook(String bookId) {
        Book book = findBookById(bookId);
        if (book == null || !book.isAvailable()) {
            return false;
        }
        bookList.remove(book);
        bookIdIndex.remove(book.getId());
        bookContainer.remove(book);
        return true;
    }

    /**
     * 根据图书编号通过 HashMap 快速查找图书。
     *
     * @param bookId 图书编号
     * @return 找到返回图书对象；未找到或编号为空返回 null
     */
    public Book findBookById(String bookId) {
        if (bookId == null) {
            return null;
        }
        return bookIdIndex.get(bookId);
    }

    /**
     * 使用 Stream API 实时过滤并返回所有可借阅图书的新列表。
     */
    public List<Book> getAvailableBooks() {
        return bookList.stream()
                .filter(Book::isAvailable)
                .collect(Collectors.toList());
    }

    /**
     * 使用 Stream API 实时过滤并返回所有已借出图书的新列表。
     */
    public List<Book> getBorrowedBooks() {
        return bookList.stream()
                .filter(book -> !book.isAvailable())
                .collect(Collectors.toList());
    }

    /**
     * 使用 Stream API 返回指定用户借阅的所有图书，按应归还日期升序排列。
     *
     * @param userId 用户编号
     * @return 匹配图书的新列表；无匹配或 userId 为空时返回空列表
     */
    public List<Book> getBooksBorrowedByUser(String userId) {
        if (userId == null || userId.isEmpty()) {
            return new ArrayList<>();
        }
        return bookList.stream()
                .filter(book -> userId.equals(book.getBorrowerId()))
                .sorted(Comparator.comparing(Book::getDueDate))
                .collect(Collectors.toList());
    }

    /**
     * 控制台输出所有图书信息。
     */
    public void displayAllBooks() {
        displayBooks(bookList, "所有图书列表");
    }

    /**
     * 通用图书列表显示方法，供全部图书等列表展示复用。
     */
    private void displayBooks(List<Book> books, String title) {
        if (books.isEmpty()) {
            System.out.println("当前没有图书");
            return;
        }
        System.out.println("\n=== " + title + " ===");
        for (Book book : books) {
            System.out.println(formatBookInfo(book));
        }
        System.out.println("共 " + books.size() + " 本图书");
    }

    /**
     * 格式化单本图书信息，供列表显示与菜单复用。
     *
     * @param book 图书；为 null 时返回占位文字
     */
    public String formatBookInfo(Book book) {
        if (book == null) {
            return "（空记录）";
        }
        return String.format("ID: %-6s | 状态: %s ISBN: %-18s  | 《%s》 %s",
                book.getId(),
                book.isAvailable() ? "可借" : "借出",
                book.getISBN(),
                book.getTitle(),
                book.getAuthor());
    }

    /**
     * 控制台输出图书总量、可借数量、已借数量与泛型容器中的图书数量。
     */
    public void displayStatistics() {
        long totalCount = bookList.size();
        long availableCount = bookList.stream().filter(Book::isAvailable).count();
        long borrowedCount = totalCount - availableCount;
        System.out.println("\n=== 图书统计信息 ===");
        System.out.println("总图书数量: " + totalCount);
        System.out.println("可借阅图书: " + availableCount);
        System.out.println("已借出图书: " + borrowedCount);
        System.out.println("\n泛型容器中的图书数量: " + bookContainer.size());
    }

    /**
     * 返回当前图书总数量。
     */
    public int getBookCount() {
        return bookList.size();
    }

    /**
     * 图书借阅：委托 {@link Book#borrow(User, Date)} 使用当前时间完成借阅规则校验与状态更新。
     *
     * @param bookId 图书编号
     * @param user   借阅用户
     * @return 借阅成功返回 true；图书或用户为空、图书不存在、已借出、用户达到上限、
     *         学生借参考书或管理员借阅等情况返回 false
     */
    public boolean borrowBook(String bookId, User user) {
        Book book = findBookById(bookId);
        if (book == null || user == null) {
            return false;
        }
        return book.borrow(user, new Date());
    }

    /**
     * 图书归还：委托 {@link Book#returnItem(Date)} 使用当前时间完成归还并同步借阅者数量。
     *
     * @param bookId 图书编号
     * @return 归还成功返回 true；图书不存在、未借出或编号为空返回 false
     */
    public boolean returnBook(String bookId) {
        Book book = findBookById(bookId);
        if (book == null) {
            return false;
        }
        return book.returnItem(new Date());
    }
}
