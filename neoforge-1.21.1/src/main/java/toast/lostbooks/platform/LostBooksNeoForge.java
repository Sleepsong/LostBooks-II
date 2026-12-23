package toast.lostbooks.platform;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import toast.lostbooks.LostBooks;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.library.DefaultPack;

import java.nio.file.Path;

@Mod(LostBooks.ID)
public final class LostBooksNeoForge {
	/** Contains the customisable books and words. */
	static final Path FOLDER = FMLPaths.CONFIGDIR.get().resolve("LostBooks");

	public LostBooksNeoForge(IEventBus modBus, ModContainer container) {
		container.registerConfig(ModConfig.Type.COMMON, NeoForgeConfig.build(LostBooksConfig::defineCommon));
		Registration.register(modBus);
		modBus.addListener(Network::register);
		modBus.addListener((FMLCommonSetupEvent event) -> setup(container));
		modBus.addListener(LostBooksNeoForge::addToCreativeTab);
		NeoForge.EVENT_BUS.register(GameEvents.class);
	}

	private static void setup(ModContainer container) {
		if (LostBooksConfig.unpackDefaultBooks.getAsBoolean()) {
			DefaultPack.unpack(container.getModInfo().getOwningFile().getFile().findResource("lostbooks_default_pack"), FOLDER);
		}
	}

	private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
			event.accept(Registration.DUSTY_BOOK);
		}
	}
}
