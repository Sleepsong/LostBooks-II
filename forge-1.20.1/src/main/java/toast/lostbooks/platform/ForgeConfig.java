package toast.lostbooks.platform;

import net.minecraftforge.common.ForgeConfigSpec;
import toast.lostbooks.config.ConfigBuilder;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class ForgeConfig implements ConfigBuilder {
	private final ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

	static ForgeConfigSpec build(Consumer<ConfigBuilder> definition) {
		ForgeConfig config = new ForgeConfig();
		definition.accept(config);
		return config.builder.build();
	}

	@Override
	public void push(String category, String comment) {
		this.builder.comment(comment).push(category);
	}

	@Override
	public void pop() {
		this.builder.pop();
	}

	@Override
	public BooleanSupplier bool(String name, boolean value, String comment) {
		return this.builder.comment(comment).define(name, value)::get;
	}

	@Override
	public IntSupplier integer(String name, int value, int min, int max, String comment) {
		return this.builder.comment(comment).defineInRange(name, value, min, max)::get;
	}

	@Override
	public DoubleSupplier chance(String name, double value, String comment) {
		return this.builder.comment(comment).defineInRange(name, value, 0.0, 1.0)::get;
	}

	@Override
	public Supplier<String> string(String name, String value, String comment) {
		return this.builder.comment(comment).define(name, value);
	}
}
