package dev.fweigel.mobutils.core.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.fweigel.mobutils.core.client.sound.SoundVolumes;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies {@link SoundVolumes} to the final channel gain. The sound instance itself is left untouched,
 * so looping and moving sounds keep working and hearing range stays vanilla.
 */
@Mixin(SoundEngine.class)
public class SoundEngineMixin {

    // Used when a sound starts.
    @ModifyExpressionValue(method = "play", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float fweigel$scaleOnPlay(float volume, @Local(argsOnly = true) SoundInstance instance) {
        return volume * SoundVolumes.multiplier(instance);
    }

    // Used every tick for moving/looping sounds and when volumes are refreshed.
    @ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
    private float fweigel$scaleOnUpdate(float volume, SoundInstance instance) {
        return volume * SoundVolumes.multiplier(instance);
    }
}
