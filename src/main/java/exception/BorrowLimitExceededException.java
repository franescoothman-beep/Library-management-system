package exception;

/**
 * 借阅上限异常：用户当前借阅数量已达到其角色允许的上限时抛出。
 */
public class BorrowLimitExceededException extends LibraryException {

    private static final long serialVersionUID = 1L;

    /**
     * @param userId 达到上限的用户编号
     * @param limit  该用户的借阅上限
     */
    public BorrowLimitExceededException(String userId, int limit) {
        super("用户 " + userId + " 已达到借阅上限 " + limit + " 本");
    }
}
