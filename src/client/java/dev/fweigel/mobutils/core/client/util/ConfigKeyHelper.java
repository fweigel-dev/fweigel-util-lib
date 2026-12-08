package dev.fweigel.mobutils.core.client.util;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class ConfigKeyHelper {

    private ConfigKeyHelper() {}

    public static KeyMapping register(String modId, String translationKey, int keyCode) {
        KeyMapping.Category keyCategory = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(modId, "general"));
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping(translationKey, keyCode, keyCategory));
    }
}
