package toast.lostbooks.api;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.adlib.SpecialWords;
import toast.lostbooks.text.AdLibText;
import toast.lostbooks.text.GameWords;

/**
 * Allows other mods, in particular those which add NPCs, to support ad-lib tags. Everything else in this mod may change at
 * any time.
 */
public final class AdLibs {
	private AdLibs() {}

	/**
	 * Replaces all ad-lib tags, using new random words each time it is called. Text created on the server should be resolved
	 * on the server.
	 *
	 * @param text   the text to be displayed
	 * @param reader the entity (usually a player) reading the text, used by tags like {@code @player.nearest;}. May be null.
	 * @return the same object if there is nothing to replace
	 */
	public static Component resolve(Component text, Entity reader) {
		return isClient(reader) ? AdLibText.resolveDisplayed(text, reader) : AdLibText.resolve(text, session(reader));
	}

	/** @see #resolve(Component, Entity) */
	public static String resolve(String text, Entity reader) {
		if (!AdLibSession.mightContainTags(text))
			return text;
		return isClient(reader) ? AdLibText.resolveDisplayed(text, reader) : session(reader).resolve(text);
	}

	private static boolean isClient(Entity reader) {
		return reader != null && reader.level().isClientSide;
	}

	private static AdLibSession session(Entity reader) {
		return AdLibText.session(reader == null ? SpecialWords.NONE : GameWords.of(reader, true));
	}
}
