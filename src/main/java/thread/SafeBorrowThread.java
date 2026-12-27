package thread;

import java.util.Date;
import java.util.Objects;
import model.Book;
import model.User;

/**
 * 线程安全的借阅线程（阶段5）。
 *
 * <p>所有线程以同一个共享 {@link Book} 实例作为锁对象，锁覆盖“检查可借状态 + 修改借阅状态”
 * 的完整过程，保证同一本图书在并发借阅时只有一个线程能够成功。</p>
 */
public class SafeBorrowThread extends Thread {

    private final Book book;
    private final User user;

    /**
     * 创建线程安全的借阅线程。
     *
     * @param name 线程名称
     * @param book 共享的图书对象（同时作为同步锁）
     * @param user 借阅用户
     */
    public SafeBorrowThread(String name, Book book, User user) {
        super(name);
        this.book = Objects.requireNonNull(book, "图书不能为空");
        this.user = Objects.requireNonNull(user, "用户不能为空");
    }

    /**
     * 模拟一次线程安全的借阅：在 {@code synchronized (book)} 内完成状态检查与借阅修改，
     * 成功或失败结果在释放锁之后输出。
     */
    @Override
    public void run() {
        System.out.println(getName() + " 开始借阅《" + book.getTitle() + "》...");
        boolean success;
        synchronized (book) {
            if (book.isAvailable()) {
                // Book.borrow 会再次校验借阅资格并完整写入借阅人、日期和借阅数量。
                success = book.borrow(user, new Date());
            } else {
                success = false;
            }
        }

        if (success) {
            System.out.println(getName() + " 借阅《" + book.getTitle() + "》成功！");
        } else {
            System.out.println(getName() + " 借阅《" + book.getTitle() + "》失败：图书已被借出或用户不满足借阅条件。");
        }
    }
}
