package toast.lostbooks.platform;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import toast.lostbooks.LostBooks;
import toast.lostbooks.config.LostBooksConfig;
import toast.lostbooks.library.DefaultPack;

import java.nio.file.Path;

@Mod(LostBooks.ID)
public final class LostBooksForge {
	/** Contains the customisable books and words. */
	static final Path FOLDER = FMLPaths.CONFIGDIR.get().resolve("LostBooks");

	@SuppressWarnings("removal") // The replacement is missing in older builds of Forge for this version.
	public LostBooksForge() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ForgeConfig.build(LostBooksConfig::defineCommon));
		ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ForgeConfig.build(LostBooksConfig::defineClient));
		Registration.register(modBus);
		Network.register();
		modBus.addListener(LostBooksForge::setup);
		modBus.addListener(LostBooksForge::addToCreativeTab);
		MinecraftForge.EVENT_BUS.register(GameEvents.class);
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientEvents::register);
	}

	private static void setup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> CriteriaTriggers.register(Registration.READ_BOOK));
		if (LostBooksConfig.unpackDefaultBooks.getAsBoolean()) {
			DefaultPack.unpack(ModList.get().getModFileById(LostBooks.ID).getFile().findResource("lostbooks_default_pack"), FOLDER);
		}
	}

	private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
			event.accept(Registration.DUSTY_BOOK);
		}
	}
}
