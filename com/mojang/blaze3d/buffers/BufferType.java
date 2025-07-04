package com.mojang.blaze3d.buffers;

import com.mojang.blaze3d.DontObfuscate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
@DontObfuscate
public enum BufferType {
	VERTICES,
	INDICES,
	PIXEL_PACK,
	COPY_READ,
	COPY_WRITE,
	PIXEL_UNPACK,
	UNIFORM;
}
