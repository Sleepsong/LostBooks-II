package toast.lostbooks.platform;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import toast.lostbooks.item.DustyBook;

import java.util.List;

final class DustyBookItem extends DustyBook {
	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable(TOOLTIP).withStyle(ChatFormatting.GRAY));
	}
}
