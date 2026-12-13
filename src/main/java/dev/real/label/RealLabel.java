package dev.real.label;

import dev.real.label.api.Label;
import dev.real.label.api.LabelApi;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(RealLabel.ID)
public final class RealLabel {
    public static final String ID = "real_label";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,ID);
    private static final TagKey<Item> POWDERS = TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath(ID,"powders"));
    private static final ModConfigSpec CONFIG;
    private static final ModConfigSpec.EnumValue<Unnamed> UNNAMED;

    enum Unnamed { GENERIC, POWDERS_ONLY, HIDDEN }

    static {
        var builder = new ModConfigSpec.Builder();
        UNNAMED = builder.defineEnum("unnamedItems",Unnamed.GENERIC);
        CONFIG = builder.build();
    }

    public static final Supplier<DataComponentType<Label>> LABEL = COMPONENTS.register("label",() ->
            DataComponentType.<Label>builder().persistent(Label.CODEC).build());
    static final Supplier<Block> PLAQUE = BLOCKS.register("label_plaque",() ->
            new PlaqueBlock(BlockBehaviour.Properties.of().strength(0.2f).noOcclusion().noCollission()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    static final Supplier<BlockEntityType<PlaqueBlock.Storage>> PLAQUE_STORAGE = ENTITIES.register("label_plaque",() ->
            BlockEntityType.Builder.of(PlaqueBlock.Storage::new,PLAQUE.get()).build(null));
    static final Supplier<Item> PAPER = ITEMS.registerItem("paper_label",PaperLabel::new);
    static final Supplier<Item> PENCIL = ITEMS.registerItem("charcoal_pencil",props -> new Item(props.stacksTo(1)));

    public RealLabel(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT,CONFIG);
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(LabelPackets.Write.TYPE,LabelPackets.Write.CODEC,LabelPackets.Write::handle)
                .playToServer(LabelPackets.Strip.TYPE,LabelPackets.Strip.CODEC,LabelPackets.Strip::handle));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        });
        NeoForge.EVENT_BUS.addListener(RealLabel::tooltip);
        NeoForge.EVENT_BUS.addListener(RealLabel::labelContainer);
    }

    public static ItemStack written(Label label,int amount) {
        ItemStack stack = new ItemStack(PAPER.get(),amount);
        stack.set(LABEL.get(),label);
        return stack;
    }

    public static Component name(ItemStack stack) {
        var label = LabelApi.label(stack);
        if (label.isPresent()) return label.get().component();
        if (stack.isEmpty() || stack.is(PAPER.get()) || stack.is(PENCIL.get())) return stack.getHoverName();
        var mode = CONFIG.isLoaded() ? UNNAMED.get() : Unnamed.GENERIC;
        if (mode == Unnamed.HIDDEN) return Component.empty();
        if (stack.is(POWDERS)) return Component.translatable("real_label.generic.powder");
        if (mode == Unnamed.POWDERS_ONLY) return stack.getHoverName();
        Item item = stack.getItem();
        String kind;
        if (stack.is(ItemTags.LOGS)) kind = "wood";
        else if (item instanceof BlockItem) kind = "block";
        else if (item instanceof ArmorItem) kind = "clothing";
        else if (item instanceof DiggerItem || item instanceof SwordItem) kind = "tool";
        else if (stack.has(DataComponents.FOOD)) kind = "food";
        else if (stack.is(ItemTags.BOATS)) kind = "boat";
        else kind = "item";
        return Component.translatable("real_label.generic."+kind);
    }

    private static void tooltip(ItemTooltipEvent event) {
        List<Component> lines = event.getToolTip();
        if (!lines.isEmpty()) lines.set(0,name(event.getItemStack()));
    }

    private static void labelContainer(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(PAPER.get()) || !stack.has(LABEL.get())
                || !PlaqueBlock.canAttach(event.getLevel(),event.getPos(),event.getFace())) return;
        InteractionResult action = stack.useOn(new UseOnContext(event.getEntity(),event.getHand(),event.getHitVec()));
        event.setCancellationResult(action);
        event.setCanceled(true);
    }
}
