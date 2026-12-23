package toast.lostbooks.text;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.level.block.entity.SignText;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.adlib.SpecialWords;
import toast.lostbooks.core.book.PageLayout;
import toast.lostbooks.platform.Platform;

import java.util.ArrayList;
import java.util.List;

public final class SignLines {
	private SignLines() {}

	/** Replaces the ad-lib tags of one side of a sign, returns the same text if there are none. */
	public static SignText resolve(SignText text, SpecialWords words, int lineWidth) {
		List<Component> lines = new ArrayList<>(SignText.LINES);
		boolean found = false;
		for (int i = 0; i < SignText.LINES; i++) {
			Component line = text.getMessage(i, false);
			lines.add(line);
			found |= AdLibText.mightContainTags(line);
		}
		if (!found)
			return text;
		AdLibSession session = AdLibText.session(words);
		List<Component> resolved = AdLibText.resolve(lines, session);
		if (resolved == lines)
			return text;
		List<Component> wrapped = wrap(resolved, lineWidth);
		for (int i = 0; i < SignText.LINES; i++) {
			text = text.setMessage(i, wrapped.get(i));
		}
		return text;
	}

	/** Signs cut off long lines. Wraps them instead, provided that enough lines at the bottom are empty. */
	private static List<Component> wrap(List<Component> lines, int lineWidth) {
		List<Component> result = new ArrayList<>();
		for (Component line : lines) {
			String text = Platform.literalText(line.getContents());
			if (text == null || !line.getSiblings().isEmpty() || !line.getStyle().equals(Style.EMPTY)) {
				result.add(line);
			}
			else {
				PageLayout.wrap(text, lineWidth).forEach(part -> result.add(Component.literal(part)));
			}
		}
		while (result.size() > SignText.LINES && result.get(result.size() - 1).getString().isBlank()) {
			result.remove(result.size() - 1);
		}
		return result.size() > SignText.LINES ? lines : result;
	}
}
