package repository;

import java.util.Objects;

/**
 * 内存仓储实现：保存的是每次编码后的 JSON 字符串，加载时重新解码为新对象。
 *
 * <p>它模拟文件仓储的“持久化快照”语义，测试中无需访问磁盘，
 * 也可用来验证同一份数据在不同 service 实例之间能否完整恢复。</p>
 */
public class InMemoryLibraryRepository implements LibraryRepository {

    private final LibraryJsonCodec codec = new LibraryJsonCodec();
    private String json;

    @Override
    public synchronized LibraryData load() {
        return json == null ? LibraryData.empty() : codec.decode(json);
    }

    @Override
    public synchronized void save(LibraryData data) {
        json = codec.encode(Objects.requireNonNull(data, "馆藏数据不能为空"));
    }
}
