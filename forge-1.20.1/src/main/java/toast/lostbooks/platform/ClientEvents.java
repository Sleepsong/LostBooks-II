package toast.lostbooks.platform;

import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.FMLPaths;
import toast.lostbooks.client.Bookmarks;

final class ClientEvents {
	private ClientEvents() {}

	static void register() {
		Bookmarks.init(FMLPaths.CONFIGDIR.get());
		MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Opening event) -> Bookmarks.screenOpened(event.getNewScreen()));
		MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Closing event) -> Bookmarks.screenClosed(event.getScreen()));
	}
}
