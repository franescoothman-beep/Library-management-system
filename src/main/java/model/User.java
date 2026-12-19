package model;

/**
 * 用户抽象基类：统一管理用户公共属性、借阅限额与借阅数量维护逻辑。
 */
public abstract class User {

    /** 用户唯一标识符，如 "S001"。 */
    protected String id;

    /** 用户姓名。 */
    protected String name;

    /** 当前已借阅物品数量。 */
    protected int borrowedCount;

    /** 最大可借阅数量，由子类通过构造方法确定。 */
    protected int maxBorrowLimit;

    /**
     * 有参构造。
     *
     * @param id             用户 ID
     * @param name           用户姓名
     * @param maxBorrowLimit 最大借阅数量（不得为负）
     * @throws IllegalArgumentException 必填字段为空白或上限为负数时抛出
     */
    protected User(String id, String name, int maxBorrowLimit) {
        this.id = requireText(id, "用户ID");
        this.name = requireText(name, "用户姓名");
        if (maxBorrowLimit < 0) {
            throw new IllegalArgumentException("最大借阅数量不能为负数：" + maxBorrowLimit);
        }
        this.borrowedCount = 0;
        this.maxBorrowLimit = maxBorrowLimit;
    }

    /** 校验必填文本字段非 null 且非空白，返回原值。 */
    protected static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        return value;
    }

    /**
     * 返回用户类型。
     */
    public abstract String getUserType();

    /**
     * 当前用户是否允许借阅。
     */
    public abstract boolean canBorrow();

    /**
     * 返回该用户的最大借阅数量。
     */
    public abstract int getBorrowLimit();

    /**
     * 返回用户基本信息。
     */
    public String getInfo() {
        return String.format("用户ID：%s | 姓名：%s | 类型：%s | 已借：%d/%d",
                id, name, getUserType(), borrowedCount, maxBorrowLimit);
    }

    /**
     * 是否已达到借阅上限。
     */
    public boolean hasReachedBorrowLimit() {
        return borrowedCount >= maxBorrowLimit;
    }

    /**
     * 借阅成功后由业务方调用：未达上限则借阅数量加一。
     *
     * @return 是否成功增加借阅数量
     */
    public boolean borrowItem() {
        if (hasReachedBorrowLimit()) {
            return false;
        }
        borrowedCount++;
        return true;
    }

    /**
     * 归还成功后由业务方调用：借阅数量减一，最低为 0。
     */
    public void returnItem() {
        if (borrowedCount > 0) {
            borrowedCount--;
        }
    }

    /**
     * 供 service 层从仓储加载数据时重置派生计数。
     *
     * <p>已借数量不直接信任存储值，而是先归零，再根据当前借出图书逐本重建；
     * 常规借还流程不应调用本方法。</p>
     */
    public void resetBorrowedCount() {
        this.borrowedCount = 0;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getBorrowedCount() {
        return borrowedCount;
    }

    public int getMaxBorrowLimit() {
        return maxBorrowLimit;
    }
}
