package dev.fweigel.mobutils.core.client.util;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Helper for registering a mod config key binding.
 *
 * <p>Usage:
 * <pre>{@code
 * configKey = ConfigKeyHelper.register(MyMod.MOD_ID, "key.mymod.config", InputConstants.KEY_U);
 * }</pre>
 */
public final class ConfigKeyHelper {

    private ConfigKeyHelper() {}

    public static KeyMapping register(String modId, String translationKey, int keyCode) {
        KeyMapping.Category keyCategory = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(modId, "general"));
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping(translationKey, keyCode, keyCategory));
    }
}
