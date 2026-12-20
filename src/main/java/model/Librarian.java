package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 图书管理员：不可借阅图书（上限为 0），负责维护馆藏与处理罚款。
 */
public class Librarian extends User {

    /** 管理员不可借阅。 */
    public static final int MAX_BORROW_LIMIT = 0;

    private String employeeId;

    /**
     * 阶段1按指导书保留的本地管理目录，仅用于领域层演示与兼容测试。
     * 阶段2起系统馆藏统一由 manager.BookManager 的数组管理，不再以该列表作为系统数据来源。
     */
    private final List<Book> managedBooks = new ArrayList<>();

    /**
     * 有参构造。
     *
     * @param id         用户 ID
     * @param name       姓名
     * @param employeeId 工号
     */
    public Librarian(String id, String name, String employeeId) {
        super(id, name, MAX_BORROW_LIMIT);
        this.employeeId = requireText(employeeId, "工号");
    }

    @Override
    public String getUserType() {
        return "LIBRARIAN";
    }

    /**
     * 管理员借阅上限为 0，始终不可借阅。
     */
    @Override
    public boolean canBorrow() {
        return !hasReachedBorrowLimit();
    }

    @Override
    public int getBorrowLimit() {
        return maxBorrowLimit;
    }

    @Override
    public String getInfo() {
        return super.getInfo() + " | 工号：" + employeeId;
    }

    /**
     * 将图书加入管理范围；null 或重复 ID 会被忽略。
     */
    public void addBook(Book book) {
        if (book == null || findBook(book.getId()) != null) {
            return;
        }
        managedBooks.add(book);
    }

    /**
     * 按图书 ID 移除管理范围内的图书；不存在时无操作。
     */
    public void removeBook(String bookId) {
        if (bookId == null) {
            return;
        }
        managedBooks.removeIf(book -> book.getId().equals(bookId));
    }

    /**
     * 按 ID 查找管理范围内的图书，未找到返回 null。
     */
    public Book findBook(String bookId) {
        if (bookId == null) {
            return null;
        }
        for (Book book : managedBooks) {
            if (book.getId().equals(bookId)) {
                return book;
            }
        }
        return null;
    }

    /**
     * 返回只读的管理图书列表。
     */
    public List<Book> getManagedBooks() {
        return Collections.unmodifiableList(managedBooks);
    }

    /**
     * 按当前系统时间处理罚款。
     */
    public double processFine(User user, LibraryItem item) {
        return processFine(user, item, new Date());
    }

    /**
     * 处理罚款：对可归还物品计算截至 currentDate 的逾期罚款。
     * 管理员本身不参与罚款计算，罚款归属由借阅业务方记录。
     *
     * @return 应缴罚款金额（元），参数无效或物品不可归还时返回 0.0
     */
    public double processFine(User user, LibraryItem item, Date currentDate) {
        if (user == null || item == null || currentDate == null) {
            return 0.0;
        }
        if (!(item instanceof IReturnable)) {
            return 0.0;
        }
        return ((IReturnable) item).calculateFine(currentDate);
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = requireText(employeeId, "工号");
    }
}
