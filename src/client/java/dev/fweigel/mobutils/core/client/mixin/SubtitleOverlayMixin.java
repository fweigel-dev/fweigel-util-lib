package dev.fweigel.mobutils.core.client.mixin;

import dev.fweigel.mobutils.core.client.sound.SoundVolumes;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sound muted through {@link SoundVolumes} shouldn't keep popping up as a subtitle. */
@Mixin(SubtitleOverlay.class)
public class SubtitleOverlayMixin {

    @Inject(method = "onPlaySound", at = @At("HEAD"), cancellable = true)
    private void fweigel$hideMuted(SoundInstance sound, WeighedSoundEvents soundEvent, float range, boolean flag, CallbackInfo ci) {
        if (SoundVolumes.multiplier(sound) <= 0.0f) ci.cancel();
    }
}
