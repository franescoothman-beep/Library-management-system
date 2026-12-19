package model;

/**
 * 图书分类枚举：限定图书只能属于预定义的几种类型。
 */
public enum BookCategory {

    /** 教材类 */
    TEXTBOOK("教材类"),

    /** 参考书类 */
    REFERENCE_BOOK("参考书类"),

    /** 小说类 */
    FICTION("小说类"),

    /** 期刊类 */
    PERIODICAL("期刊类");

    private final String displayName;

    BookCategory(String displayName) {
        this.displayName = displayName;
    }

    /**
     * 返回中文显示名，便于界面展示与详细信息输出。
     */
    public String getDisplayName() {
        return displayName;
    }
}

