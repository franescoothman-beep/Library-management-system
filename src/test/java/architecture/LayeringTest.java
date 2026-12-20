package architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.LibrarySystem;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import manager.BookManager;
import manager.UserManager;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import service.LibraryService;
import ui.Menu;
import util.GenericContainer;

/**
 * 轻量三层架构约束测试（阶段3）：表现层不直接依赖数据层，数据层改用
 * List/Map/GenericContainer 集合结构并返回 List，不再暴露数组存储或固定容量常量。
 */
class LayeringTest {

    @Test
    @DisplayName("表现层与入口的字段和构造参数不直接依赖 manager 包")
    void presentationDoesNotExposeManagers() {
        for (Class<?> type : new Class<?>[]{Menu.class, LibrarySystem.class}) {
            for (Field field : type.getDeclaredFields()) {
                assertFalse(field.getType().getName().startsWith("manager."),
                        type.getSimpleName() + " 不应持有数据层字段: " + field);
            }
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                for (Class<?> parameter : constructor.getParameterTypes()) {
                    assertFalse(parameter.getName().startsWith("manager."),
                            type.getSimpleName() + " 的构造参数不应暴露数据层: " + constructor);
                }
            }
        }
    }

    @Test
    @DisplayName("业务层只持有两个管理类依赖，不直接持有集合、映射或数组存储")
    void serviceCoordinatesManagersWithoutCollectionStorage() {
        Set<Class<?>> fieldTypes = Arrays.stream(LibraryService.class.getDeclaredFields())
                .map(Field::getType)
                .collect(Collectors.toSet());

        assertEquals(new HashSet<>(Arrays.asList(BookManager.class, UserManager.class)), fieldTypes);
        for (Field field : LibraryService.class.getDeclaredFields()) {
            assertFalse(field.getType().isArray(), "数组不应出现在业务层");
            assertFalse(Collection.class.isAssignableFrom(field.getType()), "集合应封装在数据层管理类中");
            assertFalse(Map.class.isAssignableFrom(field.getType()), "映射应封装在数据层管理类中");
        }
    }

    @Test
    @DisplayName("数据层使用指导书要求的 List、HashMap（Map 接口）与 GenericContainer 字段")
    void managersUseListsMapsAndGenericContainers() throws NoSuchFieldException {
        assertCollectionField(BookManager.class, "bookList", List.class);
        assertCollectionField(BookManager.class, "bookIdIndex", Map.class);
        assertCollectionField(BookManager.class, "bookContainer", GenericContainer.class);
        assertCollectionField(UserManager.class, "userList", List.class);
        assertCollectionField(UserManager.class, "userIdIndex", Map.class);
        assertCollectionField(UserManager.class, "userContainer", GenericContainer.class);
    }

    private static void assertCollectionField(Class<?> owner, String name, Class<?> expectedType)
            throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        assertEquals(expectedType, field.getType(), owner.getSimpleName() + "." + name + " 类型应为 " + expectedType.getSimpleName());
        assertTrue(Modifier.isPrivate(field.getModifiers()), name + " 应保持私有封装");
        assertTrue(Modifier.isFinal(field.getModifiers()), name + " 应初始化为 final，防止被替换为空集合");
    }

    @Test
    @DisplayName("管理类不再声明任何数组字段，集合查询与可选 TreeSet 方法齐全")
    void managersExposeListApisAndNoArrayFields() throws NoSuchMethodException {
        for (Class<?> type : new Class<?>[]{BookManager.class, UserManager.class}) {
            for (Field field : type.getDeclaredFields()) {
                assertFalse(field.getType().isArray(), type.getSimpleName() + " 不应再持有数组字段: " + field);
            }
        }
        assertEquals(List.class, BookManager.class.getDeclaredMethod("getAvailableBooks").getReturnType());
        assertEquals(List.class, BookManager.class.getDeclaredMethod("getBorrowedBooks").getReturnType());
        assertEquals(List.class, BookManager.class.getDeclaredMethod("getBooksBorrowedByUser", String.class).getReturnType());
        assertEquals(List.class, UserManager.class.getDeclaredMethod("getUsers").getReturnType());
        assertEquals(List.class, UserManager.class.getDeclaredMethod("searchUsersByName", String.class).getReturnType());
        assertEquals(List.class, UserManager.class.getDeclaredMethod("getUsersByType", String.class).getReturnType());
        assertNotNull(BookManager.class.getDeclaredMethod("borrowBook", String.class, User.class));
        assertNotNull(UserManager.class.getDeclaredMethod("demonstrateTreeSet"));
    }
}
