package model;

/**
 * 图书馆物品抽象基类。
 *
 * <p>统一管理所有藏品的公共属性（编号、标题、可借状态）与对象计数，
 * 并通过抽象方法为多态提供基础。</p>
 */
public abstract class LibraryItem {

    /** 已创建的图书馆物品对象总数（初值为 0）。 */
    private static int totalItems = 0;

    /** 物品唯一标识符，如 "B001"。 */
    protected String id;

    /** 物品标题，如 "Java编程思想"。 */
    protected String title;

    /** 是否可借阅，创建时默认为 true。 */
    protected boolean available;

    /**
     * 有参构造：初始化 id、title，available 默认为可借阅，并累加对象计数。
     *
     * @throws IllegalArgumentException id 或 title 为 null/空白时抛出
     */
    protected LibraryItem(String id, String title) {
        this.id = requireText(id, "物品ID");
        this.title = requireText(title, "物品标题");
        this.available = true;
        totalItems++;
    }

    /** 校验必填文本字段非 null 且非空白，返回原值。 */
    protected static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        return value;
    }

    /**
     * 返回物品类型。
     */
    public abstract String getType();

    /**
     * 返回物品详细信息。
     */
    public abstract String getDetails();

    /**
     * 当前是否可借阅。
     */
    public boolean isAvailable() {
        return available;
    }

    /**
     * 修改可借阅状态。
     */
    public void setAvailable(boolean available) {
        this.available = available;
    }

    /**
     * 返回已创建的图书馆物品对象总数。
     */
    public static int getTotalItems() {
        return totalItems;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = requireText(id, "物品ID");
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireText(title, "物品标题");
    }
}

