package model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("User 及其子类：限额、身份信息与借阅数量维护")
class UserTest {

    @Test
    @DisplayName("Student：类型 STUDENT，上限 5，初始可借")
    void studentDefaults() {
        Student student = new Student("S001", "张三", "2026001");

        assertEquals("S001", student.getId());
        assertEquals("张三", student.getName());
        assertEquals("STUDENT", student.getUserType());
        assertEquals(5, student.getBorrowLimit());
        assertEquals(5, student.getMaxBorrowLimit());
        assertEquals(Student.MAX_BORROW_LIMIT, student.getBorrowLimit());
        assertEquals(0, student.getBorrowedCount());
        assertTrue(student.canBorrow());
        assertFalse(student.hasReachedBorrowLimit());
        assertEquals("2026001", student.getStudentId());
    }

    @Test
    @DisplayName("Teacher：类型 TEACHER，上限 10，初始可借")
    void teacherDefaults() {
        Teacher teacher = new Teacher("T001", "李老师", "JS0001");

        assertEquals("TEACHER", teacher.getUserType());
        assertEquals(10, teacher.getBorrowLimit());
        assertEquals(10, teacher.getMaxBorrowLimit());
        assertEquals(0, teacher.getBorrowedCount());
        assertTrue(teacher.canBorrow());
        assertEquals("JS0001", teacher.getTeacherId());
    }

    @Test
    @DisplayName("Librarian：类型 LIBRARIAN，上限 0，始终不可借")
    void librarianCannotBorrow() {
        Librarian librarian = new Librarian("L001", "王老师", "GY0001");

        assertEquals("LIBRARIAN", librarian.getUserType());
        assertEquals(0, librarian.getBorrowLimit());
        assertEquals(0, librarian.getMaxBorrowLimit());
        assertFalse(librarian.canBorrow());
        assertTrue(librarian.hasReachedBorrowLimit());
        assertFalse(librarian.borrowItem());
        assertEquals(0, librarian.getBorrowedCount());
        assertEquals("GY0001", librarian.getEmployeeId());
    }

    @Test
    @DisplayName("Student.borrowItem：第 6 次失败，returnItem 归还后恢复可借")
    void studentBorrowCountBoundary() {
        Student student = new Student("S002", "李四", "2026002");

        for (int i = 0; i < Student.MAX_BORROW_LIMIT; i++) {
            assertTrue(student.borrowItem());
        }
        assertEquals(5, student.getBorrowedCount());
        assertTrue(student.hasReachedBorrowLimit());
        assertFalse(student.canBorrow());
        assertFalse(student.borrowItem());
        assertEquals(5, student.getBorrowedCount());

        student.returnItem();
        assertEquals(4, student.getBorrowedCount());
        assertFalse(student.hasReachedBorrowLimit());
        assertTrue(student.canBorrow());
        assertTrue(student.borrowItem());
        assertEquals(5, student.getBorrowedCount());
    }

    @Test
    @DisplayName("Teacher.borrowItem：可借满 10 本，第 11 次失败")
    void teacherBorrowCountBoundary() {
        Teacher teacher = new Teacher("T002", "赵老师", "JS0002");

        for (int i = 0; i < Teacher.MAX_BORROW_LIMIT; i++) {
            assertTrue(teacher.borrowItem());
        }
        assertEquals(10, teacher.getBorrowedCount());
        assertFalse(teacher.canBorrow());
        assertFalse(teacher.borrowItem());
        assertEquals(10, teacher.getBorrowedCount());
    }

    @Test
    @DisplayName("returnItem 不会把借阅数量减为负数")
    void returnItemNeverGoesNegative() {
        Student student = new Student("S003", "王五", "2026003");

        student.returnItem();
        student.returnItem();

        assertEquals(0, student.getBorrowedCount());
        assertTrue(student.canBorrow());
    }

    @Test
    @DisplayName("getInfo 输出身份类型与专属编号")
    void getInfoContainsIdentityDetails() {
        Student student = new Student("S004", "赵六", "2026004");
        Teacher teacher = new Teacher("T004", "钱老师", "JS0004");
        Librarian librarian = new Librarian("L004", "孙老师", "GY0004");
        student.borrowItem();

        String studentInfo = student.getInfo();
        assertTrue(studentInfo.contains("S004"));
        assertTrue(studentInfo.contains("赵六"));
        assertTrue(studentInfo.contains("STUDENT"));
        assertTrue(studentInfo.contains("1/5"));
        assertTrue(studentInfo.contains("学号：2026004"));

        String teacherInfo = teacher.getInfo();
        assertTrue(teacherInfo.contains("TEACHER"));
        assertTrue(teacherInfo.contains("0/10"));
        assertTrue(teacherInfo.contains("教师编号：JS0004"));

        String librarianInfo = librarian.getInfo();
        assertTrue(librarianInfo.contains("LIBRARIAN"));
        assertTrue(librarianInfo.contains("0/0"));
        assertTrue(librarianInfo.contains("工号：GY0004"));
    }

    @Test
    @DisplayName("各子类构造方法校验必填字段")
    void subclassConstructorsValidateRequiredFields() {
        assertThrows(IllegalArgumentException.class, () -> new Student(null, "张三", "2026001"));
        assertThrows(IllegalArgumentException.class, () -> new Student("S005", " ", "2026001"));
        assertThrows(IllegalArgumentException.class, () -> new Student("S005", "张三", ""));
        assertThrows(IllegalArgumentException.class, () -> new Teacher("T005", "李老师", null));
        assertThrows(IllegalArgumentException.class, () -> new Teacher(" ", "李老师", "JS0005"));
        assertThrows(IllegalArgumentException.class, () -> new Librarian("L005", "王老师", "  "));
        assertThrows(IllegalArgumentException.class, () -> new Librarian("L005", null, "GY0005"));
    }

    @Test
    @DisplayName("学号 / 教师编号 / 工号 setter 拒绝空白并接受合法值")
    void identitySetters() {
        Student student = new Student("S006", "张三", "2026006");
        Teacher teacher = new Teacher("T006", "李老师", "JS0006");
        Librarian librarian = new Librarian("L006", "王老师", "GY0006");

        student.setStudentId("2026066");
        teacher.setTeacherId("JS0066");
        librarian.setEmployeeId("GY0066");

        assertEquals("2026066", student.getStudentId());
        assertEquals("JS0066", teacher.getTeacherId());
        assertEquals("GY0066", librarian.getEmployeeId());
        assertThrows(IllegalArgumentException.class, () -> student.setStudentId(" "));
        assertThrows(IllegalArgumentException.class, () -> teacher.setTeacherId(null));
        assertThrows(IllegalArgumentException.class, () -> librarian.setEmployeeId(""));
    }
}

