package net.minecraft.world.level.border;

public interface BorderChangeListener {
	void onBorderSizeSet(WorldBorder border, double size);

	void onBorderSizeLerping(WorldBorder border, double oldSize, double newSize, long time);

	void onBorderCenterSet(WorldBorder border, double x, double z);

	void onBorderSetWarningTime(WorldBorder border, int warningTime);

	void onBorderSetWarningBlocks(WorldBorder border, int warningBlocks);

	void onBorderSetDamagePerBlock(WorldBorder border, double damagePerBlock);

	void onBorderSetDamageSafeZOne(WorldBorder border, double damageSafeZone);

	public static class DelegateBorderChangeListener implements BorderChangeListener {
		private final WorldBorder worldBorder;

		public DelegateBorderChangeListener(WorldBorder worldBorder) {
			this.worldBorder = worldBorder;
		}

		@Override
		public void onBorderSizeSet(WorldBorder border, double size) {
			this.worldBorder.setSize(size);
		}

		@Override
		public void onBorderSizeLerping(WorldBorder border, double oldSize, double newSize, long time) {
			this.worldBorder.lerpSizeBetween(oldSize, newSize, time);
		}

		@Override
		public void onBorderCenterSet(WorldBorder border, double x, double z) {
			this.worldBorder.setCenter(x, z);
		}

		@Override
		public void onBorderSetWarningTime(WorldBorder border, int warningTime) {
			this.worldBorder.setWarningTime(warningTime);
		}

		@Override
		public void onBorderSetWarningBlocks(WorldBorder border, int warningBlocks) {
			this.worldBorder.setWarningBlocks(warningBlocks);
		}

		@Override
		public void onBorderSetDamagePerBlock(WorldBorder border, double damagePerBlock) {
			this.worldBorder.setDamagePerBlock(damagePerBlock);
		}

		@Override
		public void onBorderSetDamageSafeZOne(WorldBorder border, double damageSafeZone) {
			this.worldBorder.setDamageSafeZone(damageSafeZone);
		}
	}
}
