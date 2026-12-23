package toast.lostbooks.text;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import toast.lostbooks.core.book.PageLayout;
import toast.lostbooks.platform.Platform;

import java.util.ArrayList;
import java.util.List;

public final class BookPages {
	private BookPages() {}

	/** Words may be longer than the tags they replace. Moves everything which does not fit on a page to additional ones. */
	public static List<Component> reflow(List<Component> pages) {
		List<Component> result = new ArrayList<>(pages.size());
		for (Component page : pages) {
			String text = Platform.literalText(page.getContents());
			if (text == null || !page.getSiblings().isEmpty() || !page.getStyle().equals(Style.EMPTY)) {
				result.add(page);
				continue;
			}
			for (String part : PageLayout.paginate(text)) {
				result.add(Component.literal(part));
			}
		}
		return result.size() > PageLayout.MAX_PAGES ? new ArrayList<>(result.subList(0, PageLayout.MAX_PAGES)) : result;
	}
}
