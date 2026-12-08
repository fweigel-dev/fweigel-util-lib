package dev.fweigel.mobutils.core.client.sound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * One shared, global volume table for every sound in the game.
 * <p>
 * Every fweigel mod that changes sound volumes (SoundUtils, HappyGhastUtils, ...) reads and writes
 * this table, so the mods never fight over a value: change it in one mod and the others show the same number.
 * <p>
 * Keys are dot boundaries of a sound event id. A sound plays at the product of every key that matches it:
 * {@code minecraft:entity.happy_ghast} (the whole mob) times {@code minecraft:entity.happy_ghast.ambient}
 * (one sound). Values go from 0 (muted) to 2 (200%). Missing keys mean 100%.
 * <p>
 * Stored in {@code config/fweigel-util-lib/sound_volumes.json}.
 */
public final class SoundVolumes {

    public static final float MIN = 0.0f;
    public static final float MAX = 2.0f;
    public static final float DEFAULT = 1.0f;

    private static final Logger LOGGER = LoggerFactory.getLogger("fweigel-util-lib");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("fweigel-util-lib").resolve("sound_volumes.json");
    private static final long SAVE_DELAY_MS = 750L;

    private static final Map<String, Float> VALUES = new ConcurrentHashMap<>();
    private static final Map<Identifier, Float> CACHE = new ConcurrentHashMap<>();
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    private static volatile boolean dirty;
    private static volatile long dirtySince;

    static {
        load();
    }

    private SoundVolumes() {}

    /** Key for a single sound, e.g. {@code minecraft:entity.happy_ghast.ambient}. */
    public static String soundKey(Identifier soundId) {
        return soundId.toString();
    }

    /**
     * Key for the group a sound belongs to, e.g. {@code minecraft:entity.happy_ghast}.
     * Null for short ids like {@code minecraft:ambient.cave} that have no group.
     */
    public static @Nullable String groupKey(Identifier soundId) {
        String path = soundId.getPath();
        int first = path.indexOf('.');
        if (first < 0) return null;
        int second = path.indexOf('.', first + 1);
        if (second < 0) return null;
        return soundId.getNamespace() + ":" + path.substring(0, second);
    }

    /** The value stored for one key (1.0 when nothing is stored). */
    public static float get(String key) {
        Float v = VALUES.get(key);
        return v == null ? DEFAULT : v;
    }

    public static boolean isChanged(String key) {
        return VALUES.containsKey(key);
    }

    /** Snapshot of every changed key. */
    public static Map<String, Float> changed() {
        return Collections.unmodifiableMap(new TreeMap<>(VALUES));
    }

    /** Final multiplier for a sound: the product of every matching key. */
    public static float multiplier(Identifier soundId) {
        if (VALUES.isEmpty()) return DEFAULT;
        Float cached = CACHE.get(soundId);
        if (cached != null) return cached;

        String full = soundId.toString();
        int pathStart = soundId.getNamespace().length() + 1;
        float m = DEFAULT;
        for (int i = full.indexOf('.', pathStart); i >= 0; i = full.indexOf('.', i + 1)) {
            Float v = VALUES.get(full.substring(0, i));
            if (v != null) m *= v;
        }
        Float v = VALUES.get(full);
        if (v != null) m *= v;

        CACHE.put(soundId, m);
        return m;
    }

    /** Multiplier for a playing sound, including volumes registered through the old {@link SoundVolumeRegistry}. */
    @SuppressWarnings("deprecation")
    public static float multiplier(SoundInstance sound) {
        if (sound instanceof UnscaledSound) return DEFAULT;
        Identifier id = sound.getIdentifier();
        return multiplier(id) * SoundVolumeRegistry.getVolume(id.getPath());
    }

    public static void set(String key, float volume) {
        float v = Math.round(clamp(volume) * 100.0f) / 100.0f;
        Float old = Math.abs(v - DEFAULT) < 0.001f ? VALUES.remove(key) : VALUES.put(key, v);
        float before = old == null ? DEFAULT : old;
        if (Math.abs(before - v) < 0.001f) return;
        changedNow();
    }

    public static void reset(String key) {
        if (VALUES.remove(key) != null) changedNow();
    }

    /** Called after every change, on the thread that made it. Use it to refresh widgets. */
    public static void addListener(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    public static float clamp(float v) {
        if (Float.isNaN(v)) return DEFAULT;
        return Math.max(MIN, Math.min(MAX, v));
    }

    private static void changedNow() {
        CACHE.clear();
        dirty = true;
        dirtySince = System.currentTimeMillis();
        refreshPlayingSounds();
        for (Runnable l : LISTENERS) l.run();
    }

    /** Applies the new volumes to sounds that are already playing, so slider changes are heard instantly. */
    private static void refreshPlayingSounds() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || !mc.isSameThread()) return;
        mc.getSoundManager().refreshCategoryVolume(SoundSource.MASTER);
    }

    /** Saves shortly after the last change, so dragging a slider doesn't write the file every frame. */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - dirtySince >= SAVE_DELAY_MS) save();
    }

    public static void flush() {
        if (dirty) save();
    }

    private static synchronized void save() {
        dirty = false;
        SaveData data = new SaveData();
        data.volumes = new TreeMap<>(VALUES);
        try {
            Files.createDirectories(FILE.getParent());
            Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(data));
            Files.move(tmp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.error("Failed to save sound volumes to {}", FILE, e);
        }
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        try {
            SaveData data = GSON.fromJson(Files.readString(FILE), new TypeToken<SaveData>() {}.getType());
            if (data == null || data.volumes == null) return;
            data.volumes.forEach((k, v) -> {
                if (k == null || v == null) return;
                float c = clamp(v);
                if (Math.abs(c - DEFAULT) >= 0.001f) VALUES.put(k, c);
            });
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to read sound volumes from {}, starting fresh", FILE, e);
        }
    }

    private static final class SaveData {
        int version = 1;
        Map<String, Float> volumes;
    }
}
