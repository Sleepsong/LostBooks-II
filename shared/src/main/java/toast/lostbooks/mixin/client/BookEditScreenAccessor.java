package toast.lostbooks.mixin.client;

import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(BookEditScreen.class)
public interface BookEditScreenAccessor {
	@Accessor("pages")
	List<String> lostbooks$getPages();

	@Accessor("currentPage")
	int lostbooks$getCurrentPage();

	@Accessor("currentPage")
	void lostbooks$setCurrentPage(int page);
}
