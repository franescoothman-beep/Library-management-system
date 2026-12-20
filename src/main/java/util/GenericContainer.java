package util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 泛型数据容器：以类型参数 {@code T} 统一承载不同实体，内部使用 {@link ArrayList} 存储。
 *
 * <p>阶段3的可选任务。容器只负责元素的增、删、计数与快照读取，
 * 不承担编号唯一性、借阅规则等业务校验；这些规则仍由管理类与领域模型负责。</p>
 *
 * @param <T> 容器保存的元素类型
 */
public class GenericContainer<T> {

    /** 容器名称，仅用于展示与日志。 */
    private final String name;

    /** 容器中的元素，按加入顺序保存。 */
    private final List<T> elements;

    /**
     * 创建指定名称的空容器。
     *
     * @param name 容器名称，不能为 null
     */
    public GenericContainer(String name) {
        this.name = Objects.requireNonNull(name, "容器名称不能为空");
        this.elements = new ArrayList<>();
    }

    /**
     * 添加一个元素；允许重复元素，由使用方决定是否需要唯一性校验。
     *
     * @param element 待添加元素，不能为 null
     * @return 添加成功返回 true；元素为 null 返回 false
     */
    public boolean add(T element) {
        if (element == null) {
            return false;
        }
        return elements.add(element);
    }

    /**
     * 删除第一个与指定元素相等的元素。
     *
     * @param element 待删除元素
     * @return 找到并删除返回 true；不存在或为 null 返回 false
     */
    public boolean remove(T element) {
        if (element == null) {
            return false;
        }
        return elements.remove(element);
    }

    /**
     * 返回当前元素数量。
     */
    public int size() {
        return elements.size();
    }

    /**
     * 返回容器名称。
     */
    public String getName() {
        return name;
    }

    /**
     * 返回元素列表的快照；修改快照不会影响容器内部状态。
     */
    public List<T> getElements() {
        return new ArrayList<>(elements);
    }
}
