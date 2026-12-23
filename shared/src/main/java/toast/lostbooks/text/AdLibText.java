package toast.lostbooks.text;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import toast.lostbooks.core.adlib.AdLibSession;
import toast.lostbooks.core.adlib.SpecialWords;
import toast.lostbooks.library.Libraries;
import toast.lostbooks.platform.Platform;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/** Replaces ad-lib tags in text components, while preserving their formatting and structure. */
public final class AdLibText {
	private AdLibText() {}

	/** Starts a session for texts which belong together, using the words of the server. */
	public static AdLibSession session(SpecialWords words) {
		return new AdLibSession(Libraries.words(), ThreadLocalRandom.current(), words, AdLibSession.UnknownTags.KEEP);
	}

	/** Whether the component might contain ad-lib tags. Texts of language files are unknown to the server and not included. */
	public static boolean mightContainTags(Component component) {
		ComponentContents contents = component.getContents();
		String literal = Platform.literalText(contents);
		if (literal != null) {
			if (AdLibSession.mightContainTags(literal))
				return true;
		}
		else if (contents instanceof TranslatableContents translatable) {
			for (Object argument : translatable.getArgs()) {
				if (argument instanceof Component child ? mightContainTags(child) : argument instanceof String text && AdLibSession.mightContainTags(text))
					return true;
			}
		}
		Component hoverText = hoverText(component.getStyle());
		if (hoverText != null && mightContainTags(hoverText))
			return true;
		for (Component sibling : component.getSiblings()) {
			if (mightContainTags(sibling))
				return true;
		}
		return false;
	}

	/** Returns the same component if there is nothing to replace. */
	public static Component resolve(Component component, AdLibSession session) {
		if (!mightContainTags(component))
			return component;
		return resolve(List.of(component), session).get(0);
	}

	/** Resolves components which are displayed one after another. */
	public static List<Component> resolve(List<Component> components, AdLibSession session) {
		List<String> texts = new ArrayList<>();
		for (Component component : components) {
			collect(component, texts);
		}
		List<String> resolved = session.resolve(texts);
		if (resolved == texts)
			return components;
		Iterator<String> iterator = resolved.iterator();
		List<Component> result = new ArrayList<>(components.size());
		for (Component component : components) {
			result.add(rebuild(component, iterator));
		}
		return result;
	}

	/**
	 * Resolves a component which is about to be displayed by the client. Since only the client knows its language files, this
	 * is the only place where tags inside of them can be found.
	 */
	public static Component resolveDisplayed(Component component, Entity viewer) {
		if (!AdLibSession.mightContainTags(component.getString()))
			return component;
		List<Style> styles = new ArrayList<>();
		List<String> texts = new ArrayList<>();
		component.visit((style, text) -> {
			styles.add(style);
			texts.add(text);
			return Optional.empty();
		}, Style.EMPTY);
		List<String> resolved = clientSession(viewer).resolve(texts);
		if (resolved == texts)
			return component;
		MutableComponent result = Component.empty();
		for (int i = 0; i < resolved.size(); i++) {
			result.append(Component.literal(resolved.get(i)).setStyle(styles.get(i)));
		}
		return result;
	}

	public static String resolveDisplayed(String text, Entity viewer) {
		return AdLibSession.mightContainTags(text) ? clientSession(viewer).resolve(text) : text;
	}

	private static AdLibSession clientSession(Entity viewer) {
		SpecialWords words = viewer == null ? SpecialWords.NONE : GameWords.of(viewer, true);
		return new AdLibSession(Libraries.clientWords(), ThreadLocalRandom.current(), words, AdLibSession.UnknownTags.KEEP);
	}

	private static void collect(Component component, List<String> texts) {
		ComponentContents contents = component.getContents();
		String literal = Platform.literalText(contents);
		if (literal != null) {
			texts.add(literal);
		}
		else if (contents instanceof TranslatableContents translatable) {
			for (Object argument : translatable.getArgs()) {
				if (argument instanceof Component child) {
					collect(child, texts);
				}
				else if (argument instanceof String text) {
					texts.add(text);
				}
			}
		}
		for (Component sibling : component.getSiblings()) {
			collect(sibling, texts);
		}
		// Not part of the visible text, so it comes last in order not to influence any articles.
		Component hoverText = hoverText(component.getStyle());
		if (hoverText != null) {
			collect(hoverText, texts);
		}
	}

	/** Consumes the texts in the same order as {@link #collect} has found them. */
	private static MutableComponent rebuild(Component component, Iterator<String> texts) {
		ComponentContents contents = component.getContents();
		MutableComponent result;
		if (Platform.literalText(contents) != null) {
			result = Component.literal(texts.next());
		}
		else if (contents instanceof TranslatableContents translatable) {
			Object[] arguments = translatable.getArgs().clone();
			for (int i = 0; i < arguments.length; i++) {
				if (arguments[i] instanceof Component child) {
					arguments[i] = rebuild(child, texts);
				}
				else if (arguments[i] instanceof String) {
					arguments[i] = texts.next();
				}
			}
			result = MutableComponent.create(new TranslatableContents(translatable.getKey(), translatable.getFallback(), arguments));
		}
		else {
			result = component.plainCopy();
		}
		for (Component sibling : component.getSiblings()) {
			result.append(rebuild(sibling, texts));
		}
		Style style = component.getStyle();
		Component hoverText = hoverText(style);
		if (hoverText != null) {
			style = style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, rebuild(hoverText, texts)));
		}
		return result.setStyle(style);
	}

	private static Component hoverText(Style style) {
		HoverEvent hover = style.getHoverEvent();
		return hover == null ? null : hover.getValue(HoverEvent.Action.SHOW_TEXT);
	}
}
