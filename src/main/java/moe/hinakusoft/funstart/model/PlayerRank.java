package moe.hinakusoft.funstart.model;

public class PlayerRank {
	private String title = "";
	private RankType type = RankType.DEFAULT;

	public PlayerRank() {
	}

	public PlayerRank(String title, RankType type) {
		this.title = title;
		this.type = type;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public RankType getType() {
		return type;
	}

	public void setType(RankType type) {
		this.type = type;
	}

	public String getFormatted() {
		if (title == null || title.isEmpty()) {
			return "";
		}
		return type.getColor() + title;
	}

	public enum RankType {
		DEFAULT("default", "\u00a7a"),
		ZANZHU("zanzhu", "\u00a7a"),
		CUSTOM("custom", "\u00a7d");

		private final String key;
		private final String color;

		RankType(String key, String color) {
			this.key = key;
			this.color = color;
		}

		public static RankType fromKey(String key) {
			for (RankType type : values()) {
				if (type.key.equalsIgnoreCase(key)) {
					return type;
				}
			}
			return DEFAULT;
		}

		public String getKey() {
			return key;
		}

		public String getColor() {
			return color;
		}
	}
}
