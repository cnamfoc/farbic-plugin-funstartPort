package moe.hinakusoft.funstart.model;

public enum FeatureFlag {
	ENCHANT("\u9644\u9b54"),
	DISENCHANT("\u9a71\u9b54"),
	WARP("\u4f20\u9001\u70b9"),
	CLAIM("\u5708\u5730"),
	MARKET("\u5e02\u573a"),
	PRANK("\u6574\u86ca"),
	ADMIN("\u7ba1\u7406"),
	MAIN_MENU("\u4e3b\u83dc\u5355"),
	CHAIN("\u8fde\u9501"),
	HARVEST("\u4e30\u6536"),
	REPAIR("\u4fee\u590d\u76f8\u5173"),
	DAILY_TASK("\u6bcf\u65e5\u4efb\u52a1"),
	CUSTOM_ITEM("\u81ea\u5b9a\u4e49\u7269\u54c1");

	private final String displayName;

	FeatureFlag(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getKey() {
		return name().toLowerCase();
	}
}
