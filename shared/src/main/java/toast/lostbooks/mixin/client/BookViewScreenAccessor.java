package toast.lostbooks.mixin.client;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BookViewScreen.class)
public interface BookViewScreenAccessor {
	@Accessor("bookAccess")
	BookViewScreen.BookAccess lostbooks$getBookAccess();

	@Accessor("currentPage")
	int lostbooks$getCurrentPage();

	/** Unlike {@link BookViewScreen#setPage}, this can be used before the screen has been initialised. */
	@Accessor("currentPage")
	void lostbooks$setCurrentPage(int page);
}
