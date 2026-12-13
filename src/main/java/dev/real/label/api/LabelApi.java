package dev.real.label.api;

import java.util.Optional;
import dev.real.label.RealLabel;
import net.minecraft.world.item.ItemStack;

public final class LabelApi {
    private LabelApi() {}

    public static Optional<Label> label(ItemStack stack) {
        return Optional.ofNullable(stack.get(RealLabel.LABEL.get()));
    }

    public static ItemStack withLabel(ItemStack stack, Label label) {
        ItemStack copy = stack.copy();
        if (!copy.isEmpty()) copy.set(RealLabel.LABEL.get(),label);
        return copy;
    }

    public static ItemStack stripLabel(ItemStack stack) {
        ItemStack copy = stack.copy();
        if (!copy.isEmpty()) copy.remove(RealLabel.LABEL.get());
        return copy;
    }

    public static String displayName(ItemStack stack) { return RealLabel.name(stack).getString(); }
}
