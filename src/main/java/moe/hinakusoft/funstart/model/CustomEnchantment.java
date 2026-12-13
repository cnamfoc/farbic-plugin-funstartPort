package moe.hinakusoft.funstart.model;

import java.util.List;

public enum CustomEnchantment {
	MINER_AGILITY("\u77ff\u5de5\u4e4b\u654f", "\u6316\u6398\u77ff\u77f3\u6982\u7387\u53cc\u500d\u6389\u843d"),
	LIFE_STEAL("\u751f\u547d\u6062\u590d", "\u51fb\u6740\u751f\u7269\u6982\u7387\u6062\u590d\u751f\u547d"),
	FROST_TRAIL("\u971c\u75d5", "\u884c\u8d70\u6982\u7387\u51cf\u901f\u9644\u8fd1\u751f\u7269"),
	ENDER_MOVE("\u9f9f\u58f3\u79fb\u52a8", "\u53d7\u4f24\u540e\u83b7\u5f97\u6297\u6027\u63d0\u5347"),
	EXPLOSIVE_THROW("\u7206\u88c2\u6295\u63b7", "\u6295\u63b7\u7269\u51fb\u4e2d\u4ea7\u751f\u7206\u70b8"),
	LEAF_HIDDEN("\u53f6\u9690", "\u6811\u53f6\u4e0b\u9690\u8eab\u5e76\u7f13\u6162\u56de\u590d"),
	TIME_SLOW("\u65f6\u95f4\u51cf\u7f13", "\u653b\u51fb\u6982\u7387\u51cf\u7f13\u76ee\u6807"),
	SHIKI_NATSUME("\u56db\u5b63\u590f\u76ee", "\u56db\u5b63\u590f\u76ee\u7684\u529b\u91cf"),
	DENSE_SHOT("\u5bc6\u96c6\u5c04\u51fb", "\u5f29\u7bad\u77e2\u5bc6\u96c6\u5c04\u51fb");

	private final String displayName;
	private final String description;

	CustomEnchantment(String displayName, String description) {
		this.displayName = displayName;
		this.description = description;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getDescription() {
		return description;
	}

	public String getKey() {
		return name().toLowerCase();
	}

	public static final List<CustomEnchantment> VALUES = List.of(values());
	public static final List<CustomEnchantment> GUI_VALUES = List.of(
		MINER_AGILITY, LIFE_STEAL, FROST_TRAIL, ENDER_MOVE,
		EXPLOSIVE_THROW, LEAF_HIDDEN, TIME_SLOW, DENSE_SHOT
	);
}
