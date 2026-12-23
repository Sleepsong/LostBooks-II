package toast.lostbooks.library;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.biome.Biome;
import toast.lostbooks.LostBooks;
import toast.lostbooks.core.book.BookRules;
import toast.lostbooks.core.book.LegacyBiomes;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Checks whether an entity drops a book. */
public final class EntityFilter {
	/** Names used by book packs made for older versions. Entities which extend these are included. */
	private static final Map<String, Class<?>> NAMES = Map.ofEntries(Map.entry("Merchant", Merchant.class), Map.entry("Npc", Npc.class),
			Map.entry("Hostile", Enemy.class), Map.entry("Player", Player.class), Map.entry("Mob", Mob.class),
			Map.entry("Monster", Monster.class), Map.entry("EnderDragon", EnderDragon.class), Map.entry("WitherBoss", WitherBoss.class),
			Map.entry("Creeper", Creeper.class), Map.entry("Skeleton", Skeleton.class), Map.entry("Spider", Spider.class),
			Map.entry("Giant", Giant.class), Map.entry("Zombie", Zombie.class), Map.entry("Slime", Slime.class),
			Map.entry("Ghast", Ghast.class), Map.entry("PigZombie", ZombifiedPiglin.class), Map.entry("Enderman", EnderMan.class),
			Map.entry("CaveSpider", CaveSpider.class), Map.entry("Silverfish", Silverfish.class), Map.entry("Blaze", Blaze.class),
			Map.entry("LavaSlime", MagmaCube.class), Map.entry("Witch", Witch.class), Map.entry("SnowMan", SnowGolem.class),
			Map.entry("VillagerGolem", IronGolem.class), Map.entry("Bat", Bat.class), Map.entry("Pig", Pig.class),
			Map.entry("Sheep", Sheep.class), Map.entry("Cow", Cow.class), Map.entry("Chicken", Chicken.class),
			Map.entry("Squid", Squid.class), Map.entry("Wolf", Wolf.class), Map.entry("MushroomCow", MushroomCow.class),
			Map.entry("Ozelot", Ocelot.class), Map.entry("Villager", Villager.class));
	/** Entries which are full class names. */
	private static final Map<String, Optional<Class<?>>> CLASSES = new ConcurrentHashMap<>();

	private EntityFilter() {}

	public static boolean canDrop(LivingEntity entity, BookRules rules) {
		for (String entry : rules.blacklist()) {
			if (matches(entity, entry, true))
				return false;
		}
		if (!isInBiome(entity, rules.biomes()))
			return false;
		if (rules.whitelist().isEmpty())
			return isDefault(entity);
		for (String entry : rules.whitelist()) {
			if (matches(entity, entry, false))
				return true;
		}
		return false;
	}

	private static boolean isDefault(Entity entity) {
		return entity instanceof Enemy || entity instanceof Npc || entity instanceof Merchant;
	}

	/** @param exact whether entities which merely extend the listed entity are not included, as is the case for blacklists */
	private static boolean matches(Entity entity, String entry, boolean exact) {
		if (entry.equals("Default"))
			return isDefault(entity);
		Class<?> type = NAMES.get(entry);
		if (type == null && entry.indexOf('.') > 0 && entry.indexOf(':') < 0) {
			type = CLASSES.computeIfAbsent(entry, EntityFilter::findClass).orElse(null);
			if (type == null)
				return false;
		}
		if (type != null)
			return exact && !type.isInterface() && type != Player.class && type != Mob.class && type != Monster.class
					? type == entity.getClass() : type.isInstance(entity);
		if (entry.startsWith("#")) {
			ResourceLocation tag = ResourceLocation.tryParse(entry.substring(1));
			return tag != null && entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, tag));
		}
		ResourceLocation id = ResourceLocation.tryParse(entry);
		return id != null && id.equals(EntityType.getKey(entity.getType()));
	}

	private static Optional<Class<?>> findClass(String name) {
		try {
			return Optional.of(Class.forName(name, false, EntityFilter.class.getClassLoader()));
		}
		catch (ClassNotFoundException | LinkageError ex) {
			LostBooks.LOG.warn("Unknown entity class {} in a book whitelist or blacklist", name);
			return Optional.empty();
		}
	}

	private static boolean isInBiome(Entity entity, List<String> biomes) {
		if (biomes.isEmpty())
			return true;
		Holder<Biome> biome = entity.level().getBiome(BlockPos.containing(entity.position()));
		for (String entry : biomes) {
			for (String modern : LegacyBiomes.translate(entry)) {
				boolean isTag = modern.startsWith("#");
				ResourceLocation id = ResourceLocation.tryParse(isTag ? modern.substring(1) : modern);
				if (id != null && (isTag ? biome.is(TagKey.create(Registries.BIOME, id)) : biome.is(id)))
					return true;
			}
		}
		return false;
	}
}
