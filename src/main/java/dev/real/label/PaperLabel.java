package dev.real.label;

import dev.real.label.api.LabelApi;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

final class PaperLabel extends BlockItem {
    PaperLabel(Properties properties) { super(RealLabel.PLAQUE.get(),properties); }

    @Override public String getDescriptionId() { return "item.real_label.paper_label"; }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (!context.getItemInHand().has(RealLabel.LABEL.get())
                || !PlaqueBlock.canAttach(context.getLevel(),context.getClickedPos(),context.getClickedFace())) return InteractionResult.PASS;
        return super.useOn(context);
    }

    @Override public boolean overrideStackedOnOther(ItemStack labels, Slot target, ClickAction click, Player player) {
        if (click != ClickAction.SECONDARY || !labels.has(RealLabel.LABEL.get())
                || target.container != player.getInventory() || !target.mayPickup(player)) return false;
        ItemStack stack = target.getItem();
        if (stack.isEmpty() || stack.is(RealLabel.PAPER.get()) || stack.is(RealLabel.PENCIL.get()) || stack.has(RealLabel.LABEL.get())) return false;
        if (labels.getCount() < stack.getCount()) {
            if (!player.level().isClientSide) player.displayClientMessage(
                    Component.translatable("real_label.need_labels",stack.getCount()),true);
            return true;
        }
        ItemStack labeled = LabelApi.withLabel(stack,labels.get(RealLabel.LABEL.get()));
        if (!target.mayPlace(labeled)) return false;
        labels.shrink(stack.getCount());
        target.setByPlayer(labeled);
        return true;
    }
}
