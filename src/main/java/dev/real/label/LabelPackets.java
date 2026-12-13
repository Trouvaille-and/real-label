package dev.real.label;

import dev.real.label.api.Label;
import dev.real.label.api.LabelApi;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

final class LabelPackets {
    record Write(String value) implements CustomPacketPayload {
        static final Type<Write> TYPE = new Type<>(id("write"));
        static final StreamCodec<RegistryFriendlyByteBuf,Write> CODEC =
                StreamCodec.composite(ByteBufCodecs.stringUtf8(72),Write::value,Write::new);
        @Override public Type<Write> type() { return TYPE; }

        static void handle(Write packet,IPayloadContext context) {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()
                    || player.containerMenu != player.inventoryMenu
                    || !player.getMainHandItem().is(RealLabel.PENCIL.get())) return;
            ItemStack blank = player.getOffhandItem();
            if (!blank.is(RealLabel.PAPER.get()) || blank.has(RealLabel.LABEL.get())) return;
            String text = packet.value.strip();
            if (!Label.valid(text)) return;
            player.setItemInHand(InteractionHand.OFF_HAND,RealLabel.written(new Label(
                    text,player.getGameProfile().getName(),0xe9cd9b,player.serverLevel().getGameTime()),blank.getCount()));
            player.displayClientMessage(Component.translatable("real_label.written"),true);
        }
    }

    record Strip(int menuId,int slotIndex) implements CustomPacketPayload {
        static final Type<Strip> TYPE = new Type<>(id("strip"));
        static final StreamCodec<RegistryFriendlyByteBuf,Strip> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT,Strip::menuId,ByteBufCodecs.VAR_INT,Strip::slotIndex,Strip::new);
        @Override public Type<Strip> type() { return TYPE; }

        static void handle(Strip packet,IPayloadContext context) {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()) return;
            var menu = player.containerMenu;
            if (menu.containerId != packet.menuId || !menu.getCarried().isEmpty() || packet.slotIndex < 0
                    || packet.slotIndex >= menu.slots.size() || !menu.stillValid(player)) return;
            var slot = menu.getSlot(packet.slotIndex);
            if (slot.container != player.getInventory() || !slot.mayPickup(player)) return;
            ItemStack stack = slot.getItem();
            if (stack.is(RealLabel.PAPER.get()) || stack.getCount() > new ItemStack(RealLabel.PAPER.get()).getMaxStackSize()) return;
            Label label = stack.get(RealLabel.LABEL.get());
            if (label == null) return;
            int amount = stack.getCount();
            slot.setByPlayer(LabelApi.stripLabel(stack));
            menu.setCarried(RealLabel.written(label,amount));
            menu.broadcastChanges();
        }
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(RealLabel.ID,path); }
}
