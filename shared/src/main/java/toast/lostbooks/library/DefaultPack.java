package toast.lostbooks.library;

import toast.lostbooks.LostBooks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/** Unpacks the included books into the config folder, where they can be customised. */
public final class DefaultPack {
	/** Increase this whenever books are added to the default pack. */
	private static final String VERSION = "3";
	private static final String MARKER = ".default_pack_version";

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
				if (Files.notExists(destination)) {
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
}
