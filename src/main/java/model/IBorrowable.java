package model;

import java.util.Date;

/**
 * 可借阅接口：定义图书馆物品可以被借阅的行为契约。
 */
public interface IBorrowable {

    /**
     * 执行借阅操作。
     *
     * @param user       借阅用户
     * @param borrowDate 借阅日期
     * @return 是否借阅成功
     */
    boolean borrow(User user, Date borrowDate);

    /**
     * 检查指定用户是否可借阅该物品。
     */
    boolean canBorrow(User user);

    /**
     * 获取应归还日期，未借出返回 null。
     */
    Date getDueDate();

    /**
     * 获取当前借阅者 ID，未借出返回 null。
     */
    String getBorrowerId();
}

