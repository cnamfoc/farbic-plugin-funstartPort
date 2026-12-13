package moe.hinakusoft.funstart.listener;

import moe.hinakusoft.funstart.gui.GuiView;
import moe.hinakusoft.funstart.util.ItemUtil;
import moe.hinakusoft.funstart.util.Text;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.LinkedHashSet;
import java.util.List;

public final class DataEditGui {
	private record Option(String name, String description, DataComponentType<?> hidden) {
		private static final Option UNBREAKABLE = new Option("\u00a76\u4e0d\u53ef\u7834\u574f", "\u00a77\u7269\u54c1\u4e0d\u4f1a\u6389\u8010\u4e45", null);
		private static final Option TOOLTIP = new Option("\u00a7d\u9690\u85cf\u989d\u5916\u4fe1\u606f", "\u00a77\u9690\u85cf\u5168\u90e8\u7269\u54c1\u63d0\u793a", null);

		private static final List<Option> ALL = List.of(
			UNBREAKABLE,
			new Option("\u00a7d\u9690\u85cf\u9644\u9b54", "\u00a77\u9690\u85cf\u539f\u7248\u9644\u9b54\u63d0\u793a", DataComponents.ENCHANTMENTS),
			new Option("\u00a7d\u9690\u85cf\u5c5e\u6027", "\u00a77\u9690\u85cf\u5c5e\u6027\u4fee\u6b63", DataComponents.ATTRIBUTE_MODIFIERS),
			new Option("\u00a7d\u9690\u85cf\u4e0d\u53ef\u7834\u574f", "\u00a77\u9690\u85cf\u4e0d\u53ef\u7834\u574f\u6807\u8bb0", DataComponents.UNBREAKABLE),
			new Option("\u00a7d\u9690\u85cf\u7834\u574f\u4fe1\u606f", "\u00a77\u9690\u85cf\u53ef\u7834\u574f\u65b9\u5757\u4fe1\u606f", DataComponents.CAN_BREAK),
			new Option("\u00a7d\u9690\u85cf\u653e\u7f6e\u4fe1\u606f", "\u00a77\u9690\u85cf\u53ef\u653e\u7f6e\u65b9\u5757\u4fe1\u606f", DataComponents.CAN_PLACE_ON),
			TOOLTIP,
			new Option("\u00a7d\u9690\u85cf\u67d3\u8272", "\u00a77\u9690\u85cf\u76ae\u9769\u67d3\u8272", DataComponents.DYED_COLOR),
			new Option("\u00a7d\u9690\u85cf\u76d4\u7532\u7eb9\u9970", "\u00a77\u9690\u85cf\u76d4\u7532\u7eb9\u9970", DataComponents.TRIM),
			new Option("\u00a7d\u9690\u85cf\u5b58\u50a8\u9644\u9b54", "\u00a77\u9690\u85cf\u9644\u9b54\u4e66\u5185\u5bb9", DataComponents.STORED_ENCHANTMENTS)
		);
	}

	private DataEditGui() {
	}

	public static void open(ServerPlayer player) {
		new EditView(player).open();
	}

	private static final class EditView extends GuiView {
		private EditView(ServerPlayer player) {
			super(player, 3);
		}

		@Override
		protected Component title() {
			return Text.legacy("\u00a74\u00a7l\u6570\u636e\u4fee\u6539");
		}

		@Override
		protected void build() {
			ItemStack held = player.getMainHandItem();
			set(13, held.isEmpty()
				? ItemUtil.named(Items.BARRIER, "\u00a7c\u8bf7\u624b\u6301\u7269\u54c1\u540e\u91cd\u8bd5")
				: held.copy());
			int[] slots = {10, 11, 12, 14, 15, 16, 19, 20, 21, 22};
			for (int i = 0; i < Option.ALL.size(); i++) {
				Option option = Option.ALL.get(i);
				boolean enabled = isEnabled(held, option);
				set(slots[i], ItemUtil.named(enabled ? Items.DYE.lime() : Items.DYE.gray(), option.name,
					List.of("\u00a77" + option.description,
						enabled ? "\u00a7a\u2714 \u5df2\u5f00\u542f" : "\u00a7c\u2718 \u5df2\u5173\u95ed",
						"\u00a7e\u70b9\u51fb\u5207\u6362")));
			}
			set(26, ItemUtil.named(Items.BARRIER, "\u00a7c\u5173\u95ed"));
		}

		@Override
		public void onClick(int slot, int button, ContainerInput input) {
			if (slot == 26) {
				player.closeContainer();
				return;
			}
			int[] slots = {10, 11, 12, 14, 15, 16, 19, 20, 21, 22};
			int index = -1;
			for (int i = 0; i < slots.length; i++) {
				if (slots[i] == slot) {
					index = i;
					break;
				}
			}
			if (index < 0) {
				return;
			}
			ItemStack held = player.getMainHandItem();
			if (held.isEmpty()) {
				player.sendSystemMessage(Text.legacy("\u00a7c\u624b\u6301\u7269\u54c1\u4e0d\u80fd\u4e3a\u7a7a"));
				player.closeContainer();
				return;
			}
			toggle(held, Option.ALL.get(index));
			player.containerMenu.broadcastChanges();
			DataEditGui.open(player);
		}

		private static boolean isEnabled(ItemStack stack, Option option) {
			if (stack.isEmpty()) {
				return false;
			}
			if (option == Option.UNBREAKABLE) {
				return stack.get(DataComponents.UNBREAKABLE) != null;
			}
			TooltipDisplay display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
			if (option == Option.TOOLTIP) {
				return display.hideTooltip();
			}
			return option.hidden != null && !display.shows(option.hidden);
		}

		private static void toggle(ItemStack stack, Option option) {
			if (option == Option.UNBREAKABLE) {
				if (stack.get(DataComponents.UNBREAKABLE) != null) {
					stack.remove(DataComponents.UNBREAKABLE);
				} else {
					stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
				}
				return;
			}
			TooltipDisplay display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
			if (option == Option.TOOLTIP) {
				TooltipDisplay updated = new TooltipDisplay(!display.hideTooltip(),
					new LinkedHashSet<>(display.hiddenComponents()));
				stack.set(DataComponents.TOOLTIP_DISPLAY, updated);
				return;
			}
			if (option.hidden != null) {
				TooltipDisplay updated = display.withHidden(option.hidden, display.shows(option.hidden));
				if (updated.hideTooltip() || !updated.hiddenComponents().isEmpty()) {
					stack.set(DataComponents.TOOLTIP_DISPLAY, updated);
				} else {
					stack.remove(DataComponents.TOOLTIP_DISPLAY);
				}
			}
		}
	}
}
