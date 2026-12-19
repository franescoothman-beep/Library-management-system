package model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * 图书类：继承 LibraryItem，并实现 IBorrowable 与 IReturnable。
 *
 * <p>封装图书的借阅、归还、逾期天数与罚款计算等核心业务规则。</p>
 */
public class Book extends LibraryItem implements IBorrowable, IReturnable {

    private static final long MILLIS_PER_DAY = 24L * 60 * 60 * 1000;

    /** 未指定分类时的默认罚款费率（元/天）。 */
    private static final double DEFAULT_FINE_PER_DAY = 0.5;

    private String author;
    private String ISBN;
    private BookCategory category;
    private int pageCount;

    /** 借阅者 ID，未借出时为 null。 */
    private String borrowerId;

    /** 借阅日期，未借出时为 null。 */
    private Date borrowDate;

    /** 应归还日期，未借出时为 null。 */
    private Date dueDate;

    /**
     * 当前借阅者引用，仅用于归还时同步其借阅数量，不参与持久化。
     */
    private transient User borrower;

    /**
     * 有参构造：初始化图书基础信息，初始状态为在馆可借。
     *
     * @param id       图书唯一编号
     * @param title    书名
     * @param author   作者（可为空字符串）
     * @param ISBN     ISBN（可为空字符串）
     * @param category 图书分类
     */
    public Book(String id, String title, String author, String ISBN, BookCategory category) {
        super(id, title);
        this.author = author == null ? "" : author;
        this.ISBN = ISBN == null ? "" : ISBN;
        this.category = category;
        this.pageCount = 0;
    }

    /**
     * 借阅图书：校验借阅资格、更新图书状态与用户借阅数量、计算应还日期。
     *
     * @return 借阅成功返回 true；用户/日期为空、已借出、用户达到上限、
     *         学生借参考书等不允许借阅的情况返回 false
     */
    @Override
    public boolean borrow(User user, Date borrowDate) {
        if (user == null || borrowDate == null || !canBorrow(user)) {
            return false;
        }
        if (!user.borrowItem()) {
            return false;
        }
        this.borrower = user;
        this.borrowerId = user.getId();
        this.borrowDate = new Date(borrowDate.getTime());
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(borrowDate);
        calendar.add(Calendar.DAY_OF_MONTH, calculateBorrowDays(user));
        this.dueDate = calendar.getTime();
        setAvailable(false);
        return true;
    }

    /**
     * 判断用户是否有资格借阅本书：
     * 图书在馆、用户允许借阅且未超上限、学生不能借参考书、仅学生和教师可借书。
     */
    @Override
    public boolean canBorrow(User user) {
        if (user == null || !isAvailable() || !user.canBorrow()) {
            return false;
        }
        if (user instanceof Student) {
            return category != BookCategory.REFERENCE_BOOK;
        }
        return user instanceof Teacher;
    }

    /**
     * 根据用户身份与图书分类计算借期（天）。
     * <ul>
     *   <li>教材：学生 60 天，教师 90 天</li>
     *   <li>参考书：学生不可借（0 天），教师 30 天</li>
     *   <li>小说：统一 30 天</li>
     *   <li>期刊及未指定分类：按角色默认借期，学生 30 天，教师 60 天</li>
     * </ul>
     */
    private int calculateBorrowDays(User user) {
        boolean teacher = user instanceof Teacher;
        if (!teacher && !(user instanceof Student)) {
            return 0;
        }
        if (category == BookCategory.TEXTBOOK) {
            return teacher ? 90 : 60;
        }
        if (category == BookCategory.REFERENCE_BOOK) {
            return teacher ? 30 : 0;
        }
        if (category == BookCategory.FICTION) {
            return 30;
        }
        return teacher ? 60 : 30;
    }

    /**
     * 归还图书：清空借阅信息、恢复在馆状态，并同步减少借阅者的借阅数量。
     *
     * @return 归还成功返回 true；图书未借出或归还日期为 null 返回 false
     */
    @Override
    public boolean returnItem(Date returnDate) {
        if (returnDate == null || borrowerId == null) {
            return false;
        }
        User previousBorrower = this.borrower;
        this.borrower = null;
        this.borrowerId = null;
        this.borrowDate = null;
        this.dueDate = null;
        setAvailable(true);
        if (previousBorrower != null) {
            previousBorrower.returnItem();
        }
        return true;
    }

    /**
     * 计算截至 currentDate 的逾期天数：未逾期或未借出返回 0；
     * 超过应还日期后不足 1 天按 1 天计。
     */
    @Override
    public int getOverdueDays(Date currentDate) {
        if (currentDate == null || borrowerId == null || dueDate == null) {
            return 0;
        }
        long overdueMillis = currentDate.getTime() - dueDate.getTime();
        if (overdueMillis <= 0) {
            return 0;
        }
        long days = (overdueMillis + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY;
        return days > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) days;
    }

    /**
     * 是否已逾期。
     */
    @Override
    public boolean isOverdue(Date currentDate) {
        return getOverdueDays(currentDate) > 0;
    }

    /**
     * 计算罚款金额（元）：逾期天数 × 分类日费率，四舍五入保留两位小数。
     * 日费率：教材 0.3、参考书 1.0、小说 0.5、期刊 0.8，未分类默认 0.5。
     */
    @Override
    public double calculateFine(Date currentDate) {
        int overdueDays = getOverdueDays(currentDate);
        if (overdueDays == 0) {
            return 0.0;
        }
        BigDecimal fine = BigDecimal.valueOf(getFineRatePerDay())
                .multiply(BigDecimal.valueOf(overdueDays))
                .setScale(2, RoundingMode.HALF_UP);
        return fine.doubleValue();
    }

    private double getFineRatePerDay() {
        if (category == null) {
            return DEFAULT_FINE_PER_DAY;
        }
        switch (category) {
            case TEXTBOOK:
                return 0.3;
            case REFERENCE_BOOK:
                return 1.0;
            case FICTION:
                return 0.5;
            case PERIODICAL:
                return 0.8;
            default:
                return DEFAULT_FINE_PER_DAY;
        }
    }

    @Override
    public String getType() {
        return "图书";
    }

    /**
     * 返回图书详细信息，包含分类、馆藏状态与借阅信息。
     */
    @Override
    public String getDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("【").append(getType()).append("】")
                .append("ID：").append(id)
                .append(" | 书名：").append(title)
                .append(" | 作者：").append(author.isEmpty() ? "未填写" : author)
                .append(" | ISBN：").append(ISBN.isEmpty() ? "未填写" : ISBN)
                .append(" | 分类：").append(category == null ? "未指定" : category.getDisplayName())
                .append(" | 页数：").append(pageCount);
        if (borrowerId == null) {
            sb.append(" | 状态：").append(isAvailable() ? "在馆可借" : "不可借阅");
        } else {
            sb.append(" | 状态：已借出（借阅者：").append(borrowerId)
                    .append("，借出日期：").append(formatDate(borrowDate))
                    .append("，应还日期：").append(formatDate(dueDate)).append("）");
        }
        return sb.toString();
    }

    private static String formatDate(Date date) {
        if (date == null) {
            return "—";
        }
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author == null ? "" : author;
    }

    public String getISBN() {
        return ISBN;
    }

    public void setISBN(String ISBN) {
        this.ISBN = ISBN == null ? "" : ISBN;
    }

    public BookCategory getCategory() {
        return category;
    }

    public void setCategory(BookCategory category) {
        this.category = category;
    }

    public int getPageCount() {
        return pageCount;
    }

    /**
     * 设置页数，不允许负数。
     */
    public void setPageCount(int pageCount) {
        if (pageCount < 0) {
            throw new IllegalArgumentException("页数不能为负数：" + pageCount);
        }
        this.pageCount = pageCount;
    }

    public Date getBorrowDate() {
        return borrowDate == null ? null : new Date(borrowDate.getTime());
    }

    @Override
    public Date getDueDate() {
        return dueDate == null ? null : new Date(dueDate.getTime());
    }

    @Override
    public String getBorrowerId() {
        return borrowerId;
    }

    /**
     * 供数据层恢复借阅信息时使用。
     */
    public void setBorrowerId(String borrowerId) {
        this.borrowerId = borrowerId;
    }

    /**
     * 供数据层恢复借阅状态时使用：直接还原借阅者、借出日期与应还日期。
     *
     * <p>与 {@link #borrow(User, Date)} 不同，本方法不重新计算应还日期、也不增加用户借阅数量；
     * 用户借阅数量由 service 层在加载全部图书后统一重建。</p>
     *
     * @param borrowerId 借阅者 ID；为 null 或空白表示清空借阅状态并恢复为在馆可借
     * @param borrowDate 借出日期；存在借阅者时不能为 null
     * @param dueDate    应还日期；存在借阅者时不能为 null
     * @param borrower   借阅者引用，可为 null（由 service 层随后绑定）
     * @throws IllegalArgumentException 借阅者存在但日期缺失，或引用与借阅者 ID 不一致时抛出
     */
    public void restoreBorrowState(String borrowerId, Date borrowDate, Date dueDate, User borrower) {
        if (borrowerId == null || borrowerId.isBlank()) {
            this.borrowerId = null;
            this.borrowDate = null;
            this.dueDate = null;
            this.borrower = null;
            setAvailable(true);
            return;
        }
        if (borrowDate == null || dueDate == null) {
            throw new IllegalArgumentException("恢复借阅状态失败：借出日期与应还日期不能为空");
        }
        if (borrower != null && !borrowerId.equals(borrower.getId())) {
            throw new IllegalArgumentException("恢复借阅状态失败：借阅者引用与借阅者ID不一致");
        }
        this.borrowerId = borrowerId;
        this.borrowDate = new Date(borrowDate.getTime());
        this.dueDate = new Date(dueDate.getTime());
        this.borrower = borrower;
        setAvailable(false);
    }
}
