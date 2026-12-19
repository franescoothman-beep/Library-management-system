package repository;

/**
 * 馆藏仓储抽象：负责整个图书馆数据快照的读取与保存。
 *
 * <p>轻量三层中的 repository 层只关心“数据如何存取”，不包含借阅资格、限额等业务规则；
 * 阶段2提供 JSON 文件实现与内存实现，阶段3再演进为泛型实体仓储与索引。</p>
 */
public interface LibraryRepository {

    /**
     * 加载馆藏快照。数据尚不存在时应返回空快照，而不是 null。
     */
    LibraryData load();

    /**
     * 保存完整馆藏快照；实现应保证一次保存要么完整生效，要么保留旧数据。
     */
    void save(LibraryData data);
}
