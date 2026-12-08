package dev.fweigel.mobutils.core.client;

import dev.fweigel.mobutils.core.client.render.WorldTextRenderer;
import dev.fweigel.mobutils.core.client.sound.SoundVolumes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class FweigelUtilLibClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            WorldTextRenderer.bakePendingGlyphs();
            SoundVolumes.tick();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> SoundVolumes.flush());
    }
}
