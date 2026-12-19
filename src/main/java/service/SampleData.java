package service;

import model.Book;
import model.BookCategory;
import model.Librarian;
import model.Student;
import model.Teacher;

/**
 * 首次运行使用的演示种子数据：3 个用户、4 本图书，覆盖三类角色与四类馆藏。
 */
public final class SampleData {

    private SampleData() {
    }

    /**
     * 仅当业务服务为空（没有任何图书和用户）时写入种子数据。
     *
     * @return 实际写入了种子数据返回 true；已有数据返回 false
     */
    public static boolean initializeIfEmpty(LibraryService service) {
        if (service == null) {
            throw new IllegalArgumentException("业务服务不能为空");
        }
        if (!service.isEmpty()) {
            return false;
        }
        service.addUser(new Student("S001", "张三", "2026001"));
        service.addUser(new Teacher("T001", "李老师", "JS0001"));
        service.addUser(new Librarian("L001", "王老师", "GY0001"));
        service.addBook(book("B001", "Java编程思想", "Bruce Eckel",
                "978-7-111-21382-6", BookCategory.TEXTBOOK, 880));
        service.addBook(book("B002", "算法导论", "Thomas H. Cormen",
                "978-7-111-40701-0", BookCategory.REFERENCE_BOOK, 780));
        service.addBook(book("B003", "三体", "刘慈欣",
                "978-7-536-69293-0", BookCategory.FICTION, 302));
        service.addBook(book("B004", "计算机学报", "中国计算机学会",
                "0254-4164", BookCategory.PERIODICAL, 180));
        return true;
    }

    private static Book book(String id, String title, String author, String isbn,
                             BookCategory category, int pageCount) {
        Book book = new Book(id, title, author, isbn, category);
        book.setPageCount(pageCount);
        return book;
    }
}
