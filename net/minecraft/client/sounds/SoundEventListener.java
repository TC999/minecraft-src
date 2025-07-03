package net.minecraft.client.sounds;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.SoundInstance;

/**
 * The SoundEventListener interface defines a listener for sound events.
 * Classes implementing this interface can be registered as listeners to receive notifications when a sound is played.
 */
@Environment(EnvType.CLIENT)
public interface SoundEventListener {
	void onPlaySound(SoundInstance sound, WeighedSoundEvents accessor, float range);
}
