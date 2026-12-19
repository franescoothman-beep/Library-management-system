package repository;

import model.Book;
import model.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 馆藏数据快照：一次读/写操作中传递的全部图书与用户。
 *
 * <p>构造时复制列表，外部对原列表的增删不会影响快照；getter 返回只读视图。</p>
 */
public final class LibraryData {

    private final List<Book> books;
    private final List<User> users;

    public LibraryData(List<Book> books, List<User> users) {
        this.books = books == null ? new ArrayList<>() : new ArrayList<>(books);
        this.users = users == null ? new ArrayList<>() : new ArrayList<>(users);
    }

    /**
     * 尚未保存过任何数据时使用的空快照。
     */
    public static LibraryData empty() {
        return new LibraryData(Collections.emptyList(), Collections.emptyList());
    }

    public List<Book> getBooks() {
        return Collections.unmodifiableList(books);
    }

    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
    }
}
