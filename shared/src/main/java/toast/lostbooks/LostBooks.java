package toast.lostbooks;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class LostBooks {
	public static final String ID = "lostbooks";
	public static final Logger LOG = LogUtils.getLogger();

	private LostBooks() {}

	public static ResourceLocation id(String path) {
		return ResourceLocation.tryParse(ID + ":" + path);
	}
}
