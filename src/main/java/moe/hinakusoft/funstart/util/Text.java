package moe.hinakusoft.funstart.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class Text {
	private Text() {
	}

	public static MutableComponent legacy(String input) {
		if (input == null || input.isEmpty()) {
			return Component.empty();
		}
		MutableComponent result = Component.empty();
		Style style = Style.EMPTY;
		StringBuilder buffer = new StringBuilder();

		for (int i = 0; i < input.length(); i++) {
			char c = input.charAt(i);
			if (c == '\u00a7' && i + 1 < input.length()) {
				ChatFormatting format = ChatFormatting.getByCode(Character.toLowerCase(input.charAt(i + 1)));
				if (format != null) {
					if (!buffer.isEmpty()) {
						result.append(Component.literal(buffer.toString()).withStyle(style));
						buffer.setLength(0);
					}
					style = format == ChatFormatting.RESET ? Style.EMPTY : style.applyLegacyFormat(format);
					i++;
					continue;
				}
			}
			buffer.append(c);
		}

		if (!buffer.isEmpty()) {
			result.append(Component.literal(buffer.toString()).withStyle(style));
		}
		return result;
	}

	public static String plain(String input) {
		if (input == null) {
			return "";
		}
		return ChatFormatting.stripFormatting(input).trim();
	}

	public static Component plainComponent(String input) {
		return Component.literal(input == null ? "" : input);
	}
}
