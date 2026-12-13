package dev.real.label;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.real.label.api.Label;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class PlaqueRenderer implements BlockEntityRenderer<PlaqueBlock.Storage> {
    private final Font font;

    private PlaqueRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RealLabel.PLAQUE_STORAGE.get(), PlaqueRenderer::new);
    }

    @Override
    public void render(PlaqueBlock.Storage storage, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        Label label = storage.label();
        if (label == null) return;

        Direction facing = storage.getBlockState().getValue(PlaqueBlock.FACING);
        FormattedCharSequence text = Component.literal(label.text()).getVisualOrderText();
        int width = font.width(text);
        float scale = Math.min(1 / 64f, 0.875f / (width + 2));
        int color = label.color();
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        int luminance = 299 * red + 587 * green + 114 * blue;
        int outline = luminance >= 128_000 ? 0xFF261C16 : 0xFFF1E3C7;
        pose.pushPose();
        pose.translate(0.5 - facing.getStepX() * 0.43, 1.12, 0.5 - facing.getStepZ() * 0.43);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.scale(scale, -scale, scale);
        font.drawInBatch8xOutline(text, -width / 2f, -font.lineHeight / 2f, 0xFF000000 | color,
                outline, pose.last().pose(), buffers, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(PlaqueBlock.Storage storage) {
        return new AABB(storage.getBlockPos()).expandTowards(0, 0.25, 0);
    }
}
