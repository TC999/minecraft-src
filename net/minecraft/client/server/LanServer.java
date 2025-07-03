package net.minecraft.client.server;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;

@Environment(EnvType.CLIENT)
public class LanServer {
	private final String motd;
	private final String address;
	private long pingTime;

	public LanServer(String motd, String address) {
		this.motd = motd;
		this.address = address;
		this.pingTime = Util.getMillis();
	}

	public String getMotd() {
		return this.motd;
	}

	public String getAddress() {
		return this.address;
	}

	/**
	 * Updates the time this LanServer was last seen.
	 */
	public void updatePingTime() {
		this.pingTime = Util.getMillis();
	}
}
