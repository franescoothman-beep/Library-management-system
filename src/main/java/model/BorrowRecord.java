package model;

import java.util.Date;

/**
 * 借阅历史记录（阶段 6 可选拓展）：保存一次借阅的图书、用户、日期快照。
 *
 * <p>记录中的图书书名和用户姓名为借阅时的快照，之后即使图书被修改或用户被删除，
 * 历史仍保持可读。借出时创建，归还时通过 {@link #markReturned(Date)} 写入归还时间，
 * 同一条记录只能归还一次。</p>
 */
public class BorrowRecord {

    private final long recordId;
    private final String bookId;
    private final String bookTitle;
    private final String userId;
    private final String userName;
    private final Date borrowDate;
    private final Date dueDate;
    private Date returnDate;

    /**
     * 创建一条借阅记录。
     *
     * @param recordId  从 1 开始递增的记录编号
     * @param bookId    图书编号
     * @param bookTitle 借阅时的书名
     * @param userId    借阅用户编号
     * @param userName  借阅时用户姓名
     * @param borrowDate 借出时间（非空）
     * @param dueDate    应还时间（非空）
     */
    public BorrowRecord(long recordId, String bookId, String bookTitle,
                        String userId, String userName, Date borrowDate, Date dueDate) {
        if (recordId <= 0) {
            throw new IllegalArgumentException("借阅记录编号必须为正数：" + recordId);
        }
        this.recordId = recordId;
        this.bookId = requireText(bookId, "图书编号");
        this.bookTitle = requireText(bookTitle, "书名");
        this.userId = requireText(userId, "用户编号");
        this.userName = requireText(userName, "用户姓名");
        this.borrowDate = copyDate(borrowDate, "借出时间");
        this.dueDate = copyDate(dueDate, "应还时间");
    }

    /**
     * 标记归还并写入归还时间。
     *
     * @throws IllegalArgumentException 归还时间为空时抛出
     * @throws IllegalStateException    记录已经归还时抛出
     */
    public void markReturned(Date returnDate) {
        if (returnDate == null) {
            throw new IllegalArgumentException("归还时间不能为空");
        }
        if (this.returnDate != null) {
            throw new IllegalStateException("该借阅记录已经归还，不能重复归还");
        }
        this.returnDate = new Date(returnDate.getTime());
    }

    public long getRecordId() {
        return recordId;
    }

    public String getBookId() {
        return bookId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public String getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public Date getBorrowDate() {
        return new Date(borrowDate.getTime());
    }

    public Date getDueDate() {
        return new Date(dueDate.getTime());
    }

    public Date getReturnDate() {
        return returnDate == null ? null : new Date(returnDate.getTime());
    }

    /**
     * 是否已经归还。
     */
    public boolean isReturned() {
        return returnDate != null;
    }

    /**
     * 当前状态：借阅中、借阅中（已逾期）、已归还或逾期归还。
     */
    public String getStatus() {
        if (returnDate == null) {
            return dueDate.before(new Date()) ? "借阅中（已逾期）" : "借阅中";
        }
        return returnDate.after(dueDate) ? "逾期归还" : "已归还";
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        return value;
    }

    private static Date copyDate(Date value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        return new Date(value.getTime());
    }
}
