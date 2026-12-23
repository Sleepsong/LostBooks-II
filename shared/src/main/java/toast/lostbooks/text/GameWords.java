package toast.lostbooks.text;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import toast.lostbooks.core.adlib.SpecialWords;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * Finds words in the world, such as the name of the nearest player.
 *
 * @param entity      the entity the text belongs to, may be null
 * @param includeSelf whether that entity can be the nearest one, which is the case if it is the reader and not the writer
 */
public record GameWords(Level level, Vec3 position, Entity entity, boolean includeSelf) implements SpecialWords {
	/** Players are found everywhere, but looking for other entities is restricted to those nearby. */
	private static final double RANGE = 64.0;

	public static SpecialWords of(Entity entity, boolean includeSelf) {
		return new GameWords(entity.level(), entity.position(), entity, includeSelf);
	}

	@Override
	public String lookup(String code) {
		// Parts of the world are loaded by other threads, which must not access it.
		if (this.level instanceof ServerLevel serverLevel && !serverLevel.getServer().isSameThread())
			return null;
		return switch (code) {
			case "entity" -> this.entity == null ? null : name(this.entity);
			case "world" -> this.level.getServer() == null ? null : this.level.getServer().getWorldData().getLevelName();
			case "world.dimension" -> Arrays.stream(this.level.dimension().location().getPath().split("[_/]"))
					.filter(part -> !part.isEmpty())
					.map(part -> part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1))
					.collect(Collectors.joining(" "));
			default -> this.findEntity(code.split("\\."));
		};
	}

	private String findEntity(String[] code) {
		List<Entity> entities = new ArrayList<>();
		if (code[0].equals("player")) {
			for (Player player : this.level.players()) {
				if (!player.isSpectator()) {
					entities.add(player);
				}
			}
		}
		else {
			double size = RANGE * 2.0;
			entities.addAll(this.level.getEntities((Entity) null, AABB.ofSize(this.position, size, size, size), candidate -> matches(code[0], candidate)));
		}
		if (!this.includeSelf) {
			entities.remove(this.entity);
		}
		if (code[1].equals("random"))
			return entities.isEmpty() ? null : name(entities.get(ThreadLocalRandom.current().nextInt(entities.size())));
		int index = code.length > 2 ? 1 : 0; // "nearest.other"
		if (entities.size() <= index)
			return null;
		entities.sort(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(this.position)));
		return name(entities.get(index));
	}

	private static boolean matches(String group, Entity entity) {
		MobCategory category = entity.getType().getCategory();
		return entity.isAlive() && switch (group) {
			case "creature" -> entity instanceof Mob;
			case "monster" -> entity instanceof Enemy;
			case "animal" -> entity instanceof Mob && !(entity instanceof Enemy) && category != MobCategory.MISC;
			default -> true;
		};
	}

	private static String name(Entity entity) {
		return entity.getName().getString();
	}
}
