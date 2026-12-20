package manager;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import model.Book;
import model.BookCategory;
import model.User;

/**
 * 图书管理类：使用固定容量数组保存图书，并提供增删查、借还、检索与统计功能。
 *
 * <p>指导书要求：内部使用 {@code Book[]}，最大容量固定为 100 本；
 * 所有访问均通过方法完成，外部不能直接访问数组字段。</p>
 */
public class BookManager {

    /** 图书数组，用于存储图书。 */
    private Book[] books;

    /** 当前图书数量。 */
    private int bookCount;

    /** 最大存储图书量。 */
    private final int MAX_BOOKS = 100;

    /**
     * 构造图书管理器：创建数组并批量添加示例图书。
     */
    public BookManager() {
        books = new Book[MAX_BOOKS];
        bookCount = 0;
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
     * 添加一本图书。
     *
     * @param book 待添加图书
     * @return 添加成功返回 true；图书为 null、数组已满或图书编号重复返回 false
     */
    public boolean addBook(Book book) {
        if (book == null || bookCount >= MAX_BOOKS) {
            return false;
        }
        if (findBookById(book.getId()) != null) {
            return false;
        }
        books[bookCount] = book;
        bookCount++;
        return true;
    }

    /**
     * 根据图书编号删除图书；已借出（或不可借）的图书不允许删除，需先归还。
     *
     * @param bookId 图书编号
     * @return 删除成功返回 true；未找到、编号为空或图书当前不可删除返回 false
     */
    public boolean deleteBook(String bookId) {
        int index = findBookIndexById(bookId);
        if (index == -1) {
            return false;
        }
        if (!books[index].isAvailable()) {
            return false;
        }
        for (int i = index; i < bookCount - 1; i++) {
            books[i] = books[i + 1];
        }
        books[bookCount - 1] = null;
        bookCount--;
        return true;
    }

    /**
     * 根据图书编号查找图书。
     *
     * @param bookId 图书编号
     * @return 找到返回图书对象；未找到或编号为空返回 null
     */
    public Book findBookById(String bookId) {
        int index = findBookIndexById(bookId);
        return index == -1 ? null : books[index];
    }

    /**
     * 根据图书编号查找数组下标，供本类内部使用。
     *
     * @param bookId 图书编号
     * @return 数组下标；未找到或编号为空返回 -1
     */
    private int findBookIndexById(String bookId) {
        if (bookId == null) {
            return -1;
        }
        for (int i = 0; i < bookCount; i++) {
            if (books[i].getId().equals(bookId)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 返回所有可借阅的图书数组（长度等于可借数量，不包含数组空位）。
     */
    public Book[] getAvailableBooks() {
        Book[] result = new Book[bookCount];
        int count = 0;
        for (int i = 0; i < bookCount; i++) {
            if (books[i].isAvailable()) {
                result[count++] = books[i];
            }
        }
        return Arrays.copyOf(result, count);
    }

    /**
     * 返回所有已借出的图书数组（长度等于已借出数量）。
     */
    public Book[] getBorrowedBooks() {
        Book[] result = new Book[bookCount];
        int count = 0;
        for (int i = 0; i < bookCount; i++) {
            if (!books[i].isAvailable()) {
                result[count++] = books[i];
            }
        }
        return Arrays.copyOf(result, count);
    }

    /**
     * 返回指定用户借阅的所有图书，按应归还日期升序排列。
     *
     * @param userId 用户编号
     * @return 匹配图书数组；无匹配或 userId 为空时返回长度为 0 的数组
     */
    public Book[] getBooksBorrowedByUser(String userId) {
        if (userId == null) {
            return new Book[0];
        }
        Book[] result = new Book[bookCount];
        int count = 0;
        for (int i = 0; i < bookCount; i++) {
            if (userId.equals(books[i].getBorrowerId())) {
                result[count++] = books[i];
            }
        }
        if (count > 1) {
            Arrays.sort(result, 0, count, Comparator.comparing(Book::getDueDate));
        }
        return Arrays.copyOf(result, count);
    }

    /**
     * 控制台格式化输出所有图书信息。
     */
    public void displayAllBooks() {
        if (bookCount == 0) {
            System.out.println("当前没有图书");
            return;
        }
        System.out.println("\n=== 所有图书列表 ===");
        for (int i = 0; i < bookCount; i++) {
            System.out.println(formatBookInfo(books[i]));
        }
        System.out.println("共 " + bookCount + " 本图书");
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
     * 控制台输出图书总量、可借数量、已借数量、剩余容量统计信息。
     */
    public void displayStatistics() {
        int availableCount = 0;
        int borrowedCount = 0;
        for (int i = 0; i < bookCount; i++) {
            if (books[i].isAvailable()) {
                availableCount++;
            } else {
                borrowedCount++;
            }
        }
        System.out.println("\n=== 图书统计信息 ===");
        System.out.println("总图书数量: " + bookCount);
        System.out.println("可借阅图书: " + availableCount);
        System.out.println("已借出图书: " + borrowedCount);
        System.out.println("可用容量: " + (MAX_BOOKS - bookCount));
    }

    /**
     * 返回当前图书总数量。
     */
    public int getBookCount() {
        return bookCount;
    }

    /**
     * 返回图书数组最大容量（固定 100）。
     */
    public int getMaxBooks() {
        return MAX_BOOKS;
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
