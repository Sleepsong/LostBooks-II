package toast.lostbooks.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.inventory.LecternMenu;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import toast.lostbooks.BookHooks;
import toast.lostbooks.command.LostBooksCommand;
import toast.lostbooks.library.Libraries;
import toast.lostbooks.text.TextHooks;
import toast.lostbooks.trade.BookTrades;

final class GameEvents {
	private GameEvents() {}

	@SubscribeEvent
	public static void addReloadListener(AddReloadListenerEvent event) {
		event.addListener(new Libraries.ReloadListener(LostBooksNeoForge.FOLDER));
	}

	@SubscribeEvent
	public static void syncDataPacks(OnDatapackSyncEvent event) {
		if (event.getPlayer() != null) {
			Network.sendWords(event.getPlayer());
		}
		else {
			event.getPlayerList().getPlayers().forEach(Network::sendWords);
		}
	}

	@SubscribeEvent
	public static void registerCommands(RegisterCommandsEvent event) {
		LostBooksCommand.register(event.getDispatcher());
	}

	@SubscribeEvent
	public static void addTrades(VillagerTradesEvent event) {
		if (event.getType() == VillagerProfession.LIBRARIAN) {
			event.getTrades().get(1).addAll(BookTrades.LIBRARIAN);
		}
	}

	@SubscribeEvent
	public static void mobDrops(LivingDropsEvent event) {
		BookHooks.mobDrops(event.getEntity(), event.getSource(), event.isRecentlyHit(), event.getDrops()::add);
	}

	@SubscribeEvent
	public static void pickUpItem(ItemEntityPickupEvent.Pre event) {
		if (event.getPlayer() instanceof ServerPlayer player && BookHooks.isPickupDenied(player, event.getItemEntity().getItem())) {
			event.setCanPickup(TriState.FALSE);
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void itemExpires(ItemExpireEvent event) {
		if (event.getExtraLife() <= 0) {
			BookHooks.itemExpires(event.getEntity());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void useItem(PlayerInteractEvent.RightClickItem event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			BookHooks.bookOpened(player, event.getItemStack());
		}
	}

	@SubscribeEvent
	public static void openContainer(PlayerContainerEvent.Open event) {
		if (event.getEntity() instanceof ServerPlayer player && event.getContainer() instanceof LecternMenu lectern) {
			BookHooks.bookOpened(player, lectern.getBook());
		}
	}

	@SubscribeEvent
	public static void chat(ServerChatEvent event) {
		event.setMessage(TextHooks.chat(event.getPlayer(), event.getMessage()));
	}

	@SubscribeEvent
	public static void entityJoined(EntityJoinLevelEvent event) {
		if (!event.getLevel().isClientSide) {
			TextHooks.entityJoined(event.getEntity());
		}
	}
}
