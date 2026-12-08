package dev.fweigel.mobutils.core.client.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

/**
 * Handles per-world GSON-based persistence for a mod.
 * Stores data in {@code <gameDir>/<folderName>/<worldId>.json}.
 *
 * <p>Usage:
 * <pre>{@code
 * private static final WorldScopedStorage<SaveData> STORAGE =
 *     new WorldScopedStorage<>("mymod", SaveData.class, MyMod.LOGGER);
 *
 * public static void loadForWorld(Minecraft client) {
 *     STORAGE.loadForWorld(client).ifPresentOrElse(
 *         data -> { /* apply data *\/ },
 *         MyConfig::reset
 *     );
 * }
 *
 * public static void save() {
 *     STORAGE.save(MyConfig.toSaveData());
 * }
 * }</pre>
 */
public class WorldScopedStorage<T> {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_REPLACE_ATTEMPTS = 4;

    private final String folderName;
    private final Class<T> dataClass;
    private final Logger logger;
    private volatile String currentWorldId;
    private volatile boolean backedUpSinceWorldLoad;

    public WorldScopedStorage(String folderName, Class<T> dataClass, Logger logger) {
        this.folderName = folderName;
        this.dataClass = dataClass;
        this.logger = logger;
    }

    /**
     * Resolves the current world, then reads and returns the saved data if present.
     * Returns {@link Optional#empty()} if no save file exists yet.
     */
    public Optional<T> loadForWorld(Minecraft client) {
        currentWorldId = WorldIdentifierResolver.resolve(client);
        backedUpSinceWorldLoad = false;
        Path path = getSavePath();
        if (path == null || !Files.exists(path)) {
            return Optional.empty();
        }
        try {
            String json = Files.readString(path);
            return Optional.ofNullable(GSON.fromJson(json, dataClass));
        } catch (IOException e) {
            logger.error("Failed to load {} data for world {}", folderName, currentWorldId, e);
            return Optional.empty();
        }
    }

    /**
     * Writes {@code data} to the current world's save file. The file is written to a temp file
     * first and then moved into place, so a crash mid-write never leaves a half-written save.
     * The previous file is copied to {@code .bak} once per world load.
     */
    public void save(T data) {
        Path path = getSavePath();
        if (path == null || data == null) return;
        try {
            Files.createDirectories(path.getParent());
            Path tempFile = withSuffix(path, ".tmp");
            Files.writeString(tempFile, GSON.toJson(data));
            backUpOncePerWorldLoad(path);
            replaceWithRetry(tempFile, path);
        } catch (IOException e) {
            logger.error("Failed to save {} data for world {}", folderName, currentWorldId, e);
        }
    }

    /**
     * Returns the path to the current world's save file, or null if no world is loaded.
     * Only valid after {@link #loadForWorld} has been called.
     */
    public Path getActivePath() {
        return getSavePath();
    }

    private void backUpOncePerWorldLoad(Path path) {
        if (backedUpSinceWorldLoad) return;
        try {
            if (Files.exists(path)) {
                Files.copy(path, withSuffix(path, ".bak"), REPLACE_EXISTING);
            }
            backedUpSinceWorldLoad = true;
        } catch (IOException e) {
            logger.warn("Failed to back up {}", path, e);
        }
    }

    // Windows can briefly lock the target (antivirus, indexer), so retry a few times before giving up.
    private static void replaceWithRetry(Path source, Path target) throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                replace(source, target);
                return;
            } catch (FileSystemException e) {
                if (attempt == MAX_REPLACE_ATTEMPTS) throw e;
                try {
                    Thread.sleep(25L * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private static void replace(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, ATOMIC_MOVE, REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, REPLACE_EXISTING);
        }
    }

    private static Path withSuffix(Path path, String suffix) {
        return path.resolveSibling(path.getFileName() + suffix);
    }

    private Path getSavePath() {
        if (currentWorldId == null) return null;
        return FabricLoader.getInstance().getGameDir()
                .resolve(folderName)
                .resolve(currentWorldId + ".json");
    }
}
