package model;

/**
 * 学生用户：最多同时借阅 5 本书。
 */
public class Student extends User {

    /** 学生最大借阅数量。 */
    public static final int MAX_BORROW_LIMIT = 5;

    private String studentId;

    /**
     * 有参构造。
     *
     * @param id        用户 ID
     * @param name      姓名
     * @param studentId 学号
     */
    public Student(String id, String name, String studentId) {
        super(id, name, MAX_BORROW_LIMIT);
        this.studentId = requireText(studentId, "学号");
    }

    @Override
    public String getUserType() {
        return "STUDENT";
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
        return super.getInfo() + " | 学号：" + studentId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = requireText(studentId, "学号");
    }
}

