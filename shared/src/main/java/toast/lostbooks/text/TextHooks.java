package toast.lostbooks.text;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec3;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.core.adlib.SpecialWords;

import java.util.HashMap;
import java.util.Map;

/**
 * Called wherever text enters the game. Everything here happens on the server and once per text, so all players see the
 * same words. All methods return the same object if there is nothing to replace.
 */
public final class TextHooks {
	/** Messages to several players are sent to one after another. This makes sure that all of them receive the same words. */
	private static final Map<Component, Component> THIS_TICK = new HashMap<>();
	private static final int MAX_CACHED = 256;
	private static int cacheTick = -1;

	private TextHooks() {}

	/** A chat message typed by a player. */
	public static Component chat(ServerPlayer author, Component message) {
		if (!LostBooksConfig.adLibChat.getAsBoolean() || !AdLibText.mightContainTags(message))
			return message;
		return AdLibText.resolve(message, AdLibText.session(GameWords.of(author, false)));
	}

	/** A message which is part of a command, like /say or /msg. */
	public static Component commandMessage(CommandSourceStack source, Component message) {
		if (!LostBooksConfig.adLibChat.getAsBoolean() || !AdLibText.mightContainTags(message))
			return message;
		return AdLibText.resolve(message, AdLibText.session(wordsFor(source, null)));
	}

	/** Anything else displayed in the chat or action bar of a player. */
	public static Component systemMessage(ServerPlayer receiver, Component message) {
		if (!LostBooksConfig.adLibSystemMessages.getAsBoolean() || !AdLibText.mightContainTags(message) || isRawData(message))
			return message;
		return oncePerTick(receiver.getServer(), message, GameWords.of(receiver, true));
	}

	/** The output of /data and /lostbooks is there to look at what is really stored, for example the dialogue of an NPC. */
	private static boolean isRawData(Component message) {
		return message.getContents() instanceof TranslatableContents translatable
				&& (translatable.getKey().startsWith("commands.data.") || translatable.getKey().startsWith("commands.lostbooks."));
	}

	/** Text of commands, books, loot tables and the like, at the moment their selectors and scores are inserted. */
	public static MutableComponent dynamicText(CommandSourceStack source, Entity entity, MutableComponent text) {
		if (!LostBooksConfig.adLibSystemMessages.getAsBoolean() || !AdLibText.mightContainTags(text))
			return text;
		MinecraftServer server = source != null ? source.getServer() : entity != null ? entity.getServer() : null;
		Component resolved = oncePerTick(server, text, wordsFor(source, entity));
		return resolved instanceof MutableComponent mutable ? mutable : resolved.copy();
	}

	/** The name given to an entity. */
	public static Component entityName(Entity entity, Component name) {
		if (name == null || !LostBooksConfig.adLibEntityNames.getAsBoolean() || !AdLibText.mightContainTags(name))
			return name;
		if (!(entity.level() instanceof ServerLevel level) || !level.getServer().isSameThread())
			return name; // If the entity is being loaded, this is done as soon as it joins the world.
		return AdLibText.resolve(name, AdLibText.session(GameWords.of(entity, false)));
	}

	/** Called when an entity joins the world. */
	public static void entityJoined(Entity entity) {
		Component name = entity.getCustomName();
		if (name != null) {
			Component resolved = entityName(entity, name);
			if (resolved != name) {
				entity.setCustomName(resolved);
			}
		}
	}

	/** One side of a sign. */
	public static SignText sign(SignBlockEntity sign, Entity author, SignText text) {
		if (!LostBooksConfig.adLibSigns.getAsBoolean() || !(sign.getLevel() instanceof ServerLevel level))
			return text;
		SpecialWords words = new GameWords(level, Vec3.atCenterOf(sign.getBlockPos()), author, false);
		return SignLines.resolve(text, words, sign.getMaxTextLineWidth());
	}

	/** Called once for every loaded sign, which finds those placed by structures or commands. */
	public static void signLoaded(SignBlockEntity sign) {
		sign.updateText(text -> sign(sign, null, text), true);
		sign.updateText(text -> sign(sign, null, text), false);
	}

	private static SpecialWords wordsFor(CommandSourceStack source, Entity entity) {
		if (source != null && source.getLevel() != null)
			return new GameWords(source.getLevel(), source.getPosition(), source.getEntity(), false);
		return entity == null ? SpecialWords.NONE : GameWords.of(entity, true);
	}

	private static Component oncePerTick(MinecraftServer server, Component text, SpecialWords words) {
		if (server == null || !server.isSameThread())
			return AdLibText.resolve(text, AdLibText.session(words));
		if (cacheTick != server.getTickCount() || THIS_TICK.size() >= MAX_CACHED) {
			cacheTick = server.getTickCount();
			THIS_TICK.clear();
		}
		Component resolved = THIS_TICK.get(text);
		if (resolved == null) {
			resolved = AdLibText.resolve(text, AdLibText.session(words));
			THIS_TICK.put(text, resolved);
		}
		return resolved;
	}
}
