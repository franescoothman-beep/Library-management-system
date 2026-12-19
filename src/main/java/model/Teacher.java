package model;

/**
 * 教师用户：最多同时借阅 10 本书。
 */
public class Teacher extends User {

    /** 教师最大借阅数量。 */
    public static final int MAX_BORROW_LIMIT = 10;

    private String teacherId;

    /**
     * 有参构造。
     *
     * @param id        用户 ID
     * @param name      姓名
     * @param teacherId 教师编号
     */
    public Teacher(String id, String name, String teacherId) {
        super(id, name, MAX_BORROW_LIMIT);
        this.teacherId = requireText(teacherId, "教师编号");
    }

    @Override
    public String getUserType() {
        return "TEACHER";
    }

    /**
     * 未达到借阅上限时允许借阅。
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
        return super.getInfo() + " | 教师编号：" + teacherId;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(String teacherId) {
        this.teacherId = requireText(teacherId, "教师编号");
    }
}

