package dev.real.label;

import dev.real.label.api.Label;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid=RealLabel.ID,value=Dist.CLIENT)
final class LabelClient {
    @SubscribeEvent
    static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        PlaqueRenderer.registerRenderer(event);
    }

    @SubscribeEvent
    static void openEditor(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND
                || !event.getItemStack().is(RealLabel.PENCIL.get())) return;
        var blank = event.getEntity().getOffhandItem();
        if (!blank.is(RealLabel.PAPER.get()) || blank.has(RealLabel.LABEL.get())) return;
        Minecraft.getInstance().setScreen(new Editor());
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    static void strip(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_RIGHT || !Screen.hasShiftDown()
                || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        var slot = screen.getSlotUnderMouse();
        var player = Minecraft.getInstance().player;
        if (slot == null || player == null || slot.container != player.getInventory()
                || !screen.getMenu().getCarried().isEmpty() || !slot.getItem().has(RealLabel.LABEL.get())
                || slot.getItem().is(RealLabel.PAPER.get())) return;
        PacketDistributor.sendToServer(new LabelPackets.Strip(screen.getMenu().containerId,slot.index));
        event.setCanceled(true);
    }

    private static final class Editor extends Screen {
        private EditBox input;
        private Button save;

        Editor() { super(Component.translatable("real_label.editor.title")); }

        @Override protected void init() {
            String previous = input == null ? "" : input.getValue();
            int x = width/2-100, y = height/2;
            input = addRenderableWidget(new EditBox(font,x,y-13,200,20,
                    Component.translatable("real_label.editor.title")));
            input.setMaxLength(72);
            input.setFilter(text -> text.codePointCount(0,text.length()) <= Label.MAX_LENGTH);
            input.setValue(previous);
            save = addRenderableWidget(Button.builder(Component.translatable("real_label.editor.save"),button -> submit())
                    .bounds(x,y+19,96,20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.cancel"),button -> onClose())
                    .bounds(x+104,y+19,96,20).build());
            input.setResponder(value -> save.active = Label.valid(value.strip()));
            save.active = Label.valid(previous.strip());
            setInitialFocus(input);
        }

        private void submit() {
            String text = input.getValue().strip();
            if (!Label.valid(text)) return;
            PacketDistributor.sendToServer(new LabelPackets.Write(text));
            onClose();
        }

        @Override public boolean keyPressed(int key,int scanCode,int modifiers) {
            if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && save.active) {
                submit();
                return true;
            }
            return super.keyPressed(key,scanCode,modifiers);
        }

        @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partialTick) {
            super.render(graphics,mouseX,mouseY,partialTick);
            graphics.drawCenteredString(font,title,width/2,height/2-39,0xffffff);
            graphics.drawCenteredString(font,Component.translatable("real_label.editor.limit",Label.MAX_LENGTH),
                    width/2,height/2-26,0xc8c8c8);
        }

        @Override public boolean isPauseScreen() { return false; }
    }
}
