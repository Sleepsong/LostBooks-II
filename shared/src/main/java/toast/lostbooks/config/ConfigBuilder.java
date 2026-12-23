package toast.lostbooks.config;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** The config systems of the supported mod loaders only differ in their package. */
public interface ConfigBuilder {
	void push(String category, String comment);

	void pop();

	BooleanSupplier bool(String name, boolean value, String comment);

	IntSupplier integer(String name, int value, int min, int max, String comment);

	/** A probability from 0 to 1. */
	DoubleSupplier chance(String name, double value, String comment);

	Supplier<String> string(String name, String value, String comment);
}
