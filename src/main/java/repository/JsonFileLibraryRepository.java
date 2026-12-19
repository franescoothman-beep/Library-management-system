package repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/**
 * 基于本地 JSON 文件的馆藏仓储。
 *
 * <p>文件布局（位于构造时传入的数据目录）：</p>
 * <ul>
 *   <li>{@value #DATA_FILE_NAME}：当前数据文件，UTF-8 编码、格式化 JSON；</li>
 *   <li>{@value #BACKUP_FILE_NAME}：上一次成功保存时的数据文件备份。</li>
 * </ul>
 *
 * <p>保存流程：先把新内容完整写入同目录临时文件，再把旧主文件复制为备份，
 * 最后用原子移动替换主文件；任一步失败都不会留下半截 JSON 作为主文件。
 * 主文件缺失或损坏时自动尝试备份并修复主文件，两者都不可用时抛出
 * {@link IllegalStateException}。</p>
 */
public class JsonFileLibraryRepository implements LibraryRepository {

    public static final String DATA_FILE_NAME = "library.json";
    public static final String BACKUP_FILE_NAME = "library.json.bak";

    private final Path dataDir;
    private final Path dataFile;
    private final Path backupFile;
    private final LibraryJsonCodec codec = new LibraryJsonCodec();

    /**
     * @param dataDir 数据目录；不存在时会在第一次保存时自动创建
     */
    public JsonFileLibraryRepository(Path dataDir) {
        this.dataDir = Objects.requireNonNull(dataDir, "数据目录不能为空");
        this.dataFile = dataDir.resolve(DATA_FILE_NAME);
        this.backupFile = dataDir.resolve(BACKUP_FILE_NAME);
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Path getDataFile() {
        return dataFile;
    }

    public Path getBackupFile() {
        return backupFile;
    }

    /**
     * 读取当前数据文件；若主文件损坏或缺失但备份有效，则从备份恢复并重写主文件。
     */
    @Override
    public synchronized LibraryData load() {
        if (!Files.exists(dataFile)) {
            if (Files.exists(backupFile)) {
                return recoverFromBackup(null);
            }
            return LibraryData.empty();
        }
        try {
            return codec.decode(Files.readString(dataFile, StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException primaryError) {
            if (Files.exists(backupFile)) {
                return recoverFromBackup(primaryError);
            }
            if (primaryError instanceof IOException io) {
                throw new IllegalStateException("读取馆藏数据文件失败：" + dataFile, io);
            }
            throw new IllegalStateException("馆藏数据文件损坏，且没有可用备份：" + dataFile, primaryError);
        }
    }

    /**
     * 原子保存完整馆藏快照；保存成功前旧主文件保持不动。
     */
    @Override
    public synchronized void save(LibraryData data) {
        String json = codec.encode(Objects.requireNonNull(data, "馆藏数据不能为空"));
        try {
            writeAtomically(json, true);
        } catch (IOException e) {
            throw new IllegalStateException("保存馆藏数据文件失败：" + dataFile, e);
        }
    }

    /**
     * 用备份恢复主文件。恢复时不再把损坏的旧主文件复制为备份，避免覆盖唯一的好备份。
     */
    private LibraryData recoverFromBackup(Throwable primaryError) {
        try {
            LibraryData recovered = codec.decode(Files.readString(backupFile, StandardCharsets.UTF_8));
            writeAtomically(codec.encode(recovered), false);
            return recovered;
        } catch (IOException | RuntimeException backupError) {
            IllegalStateException failure = new IllegalStateException(
                    "馆藏数据文件损坏且备份不可用：" + backupFile, backupError);
            if (primaryError != null) {
                failure.addSuppressed(primaryError);
            }
            throw failure;
        }
    }

    private void writeAtomically(String json, boolean backupExisting) throws IOException {
        Files.createDirectories(dataDir);
        Path tempFile = Files.createTempFile(dataDir, "library-", ".tmp");
        try {
            Files.writeString(tempFile, json, StandardCharsets.UTF_8);
            if (backupExisting && Files.exists(dataFile)) {
                Files.copy(dataFile, backupFile, StandardCopyOption.REPLACE_EXISTING);
            }
            moveReplacing(tempFile, dataFile);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
