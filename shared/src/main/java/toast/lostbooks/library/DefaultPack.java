package toast.lostbooks.library;

import toast.lostbooks.LostBooks;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Unpacks the included books into the config folder, where they can be customised. */
public final class DefaultPack {
	/** Increase this whenever books are added to the default pack. */
	private static final String VERSION = "3";
	private static final String MARKER = ".default_pack_version";
	/** The hashes of files which have been changed since the version for Minecraft 1.12.2, without carriage returns. */
	private static final Set<String> OUTDATED = Set.of(
			"9cec2130b291492793b066e7dab2f28fa218ce6bcb5df0e0de2a6f09e609998c", // howTo.txt
			"b8430f27c4884c451b186287bc7ba159e5b99d072622f49f53d2a217791bb9e0", // howTo/adLib.book
			"0b5fdc0a24419b27b38c4cfc209ff24a2fdc1d156fdece9fee9361001e37715f"); // howTo/customBook.book

	private DefaultPack() {}

	/**
	 * @param source the folder inside of the mod file
	 * @param target the folder inside of the config folder
	 */
	public static void unpack(Path source, Path target) {
		try {
			Path marker = target.resolve(MARKER);
			if (Files.isRegularFile(marker) && Files.readString(marker).trim().equals(VERSION))
				return;
			List<Path> files;
			try (Stream<Path> stream = Files.walk(source)) {
				files = stream.filter(Files::isRegularFile).toList();
			}
			int unpacked = 0;
			for (Path file : files) {
				// Both paths may belong to different file systems, thus the detour using a string.
				Path destination = target.resolve(source.relativize(file).toString());
				if (Files.notExists(destination) || isOutdated(destination)) {
					Files.createDirectories(destination.getParent());
					Files.write(destination, Files.readAllBytes(file));
					unpacked++;
				}
			}
			Files.writeString(marker, VERSION);
			LostBooks.LOG.info("Unpacked {} files of the default book pack to {}", unpacked, target);
		}
		catch (IOException ex) {
			LostBooks.LOG.error("Failed to unpack the default book pack to {}", target, ex);
		}
	}

	/** Whether the file is the original of an older version. Anything edited by the user is left alone. */
	private static boolean isOutdated(Path file) throws IOException {
		if (!Files.isRegularFile(file))
			return false;
		byte[] content = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1).replace("\r", "").getBytes(StandardCharsets.ISO_8859_1);
		try {
			return OUTDATED.contains(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IOException(ex); // Every Java runtime is required to support it.
		}
	}
}
