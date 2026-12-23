package toast.lostbooks.platform;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import toast.lostbooks.LostBooks;
import toast.lostbooks.client.Bookmarks;
import toast.lostbooks.config.LostBooksConfig;

@Mod(value = LostBooks.ID, dist = Dist.CLIENT)
public final class LostBooksNeoForgeClient {
	public LostBooksNeoForgeClient(ModContainer container) {
		container.registerConfig(ModConfig.Type.CLIENT, NeoForgeConfig.build(LostBooksConfig::defineClient));
		Bookmarks.init(FMLPaths.CONFIGDIR.get());
		NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening event) -> Bookmarks.screenOpened(event.getNewScreen()));
		NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing event) -> Bookmarks.screenClosed(event.getScreen()));
	}
}
