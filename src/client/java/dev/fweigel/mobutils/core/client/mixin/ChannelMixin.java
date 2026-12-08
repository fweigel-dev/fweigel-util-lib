package dev.fweigel.mobutils.core.client.mixin;

import com.mojang.blaze3d.audio.Channel;
import dev.fweigel.mobutils.core.client.sound.SoundVolumes;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** OpenAL caps a source at 100% by default. Raise the cap so sounds can be boosted up to 200%. */
@Mixin(Channel.class)
public class ChannelMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void fweigel$allowBoost(int src, CallbackInfo ci) {
        AL10.alSourcef(src, AL10.AL_MAX_GAIN, SoundVolumes.MAX);
    }
}
