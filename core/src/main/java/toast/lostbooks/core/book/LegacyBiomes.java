package toast.lostbooks.core.book;

import java.util.List;
import java.util.Map;

/** Translates the numeric biome ids used until Minecraft 1.12.2. */
public final class LegacyBiomes {
	private static final Map<Integer, List<String>> BY_ID = Map.ofEntries(
			biome(0, "ocean"), biome(1, "plains"), biome(2, "desert"), biome(3, "windswept_hills"), biome(4, "forest"),
			biome(5, "taiga"), biome(6, "swamp"), biome(7, "river"), Map.entry(8, List.of("#minecraft:is_nether")),
			Map.entry(9, List.of("#minecraft:is_end")), biome(10, "frozen_ocean"), biome(11, "frozen_river"),
			biome(12, "snowy_plains"), biome(13, "snowy_slopes", "frozen_peaks", "jagged_peaks"), biome(14, "mushroom_fields"),
			biome(15, "mushroom_fields"), biome(16, "beach"), biome(17, "desert"), biome(18, "forest"), biome(19, "taiga"),
			biome(20, "windswept_hills"), biome(21, "jungle"), biome(22, "jungle"), biome(23, "sparse_jungle"),
			biome(24, "deep_ocean"), biome(25, "stony_shore"), biome(26, "snowy_beach"), biome(27, "birch_forest"),
			biome(28, "birch_forest"), biome(29, "dark_forest"), biome(30, "snowy_taiga"), biome(31, "snowy_taiga"),
			biome(32, "old_growth_pine_taiga"), biome(33, "old_growth_pine_taiga"), biome(34, "windswept_forest"),
			biome(35, "savanna"), biome(36, "savanna_plateau"), biome(37, "badlands"), biome(38, "wooded_badlands"),
			biome(39, "badlands"), biome(127, "the_void"), biome(129, "sunflower_plains"), biome(130, "desert"),
			biome(131, "windswept_gravelly_hills"), biome(132, "flower_forest"), biome(133, "taiga"), biome(134, "swamp"),
			biome(140, "ice_spikes"), biome(149, "jungle"), biome(151, "sparse_jungle"), biome(155, "old_growth_birch_forest"),
			biome(156, "old_growth_birch_forest"), biome(157, "dark_forest"), biome(158, "snowy_taiga"),
			biome(160, "old_growth_spruce_taiga"), biome(161, "old_growth_spruce_taiga"), biome(162, "windswept_gravelly_hills"),
			biome(163, "windswept_savanna"), biome(164, "windswept_savanna"), biome(165, "eroded_badlands"),
			biome(166, "wooded_badlands"), biome(167, "badlands"));

	private LegacyBiomes() {}

	private static Map.Entry<Integer, List<String>> biome(int id, String... names) {
		return Map.entry(id, java.util.Arrays.stream(names).map("minecraft:"::concat).toList());
	}

	/** Returns the modern ids (or tags, starting with '#') for an entry of a biome list. */
	public static List<String> translate(String entry) {
		if (!entry.isEmpty() && entry.length() < 9 && entry.chars().allMatch(c -> c >= '0' && c <= '9'))
			return BY_ID.getOrDefault(Integer.parseInt(entry), List.of());
		return List.of(entry);
	}
}
