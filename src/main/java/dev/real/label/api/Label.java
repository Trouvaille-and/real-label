package dev.real.label.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;

public record Label(String text, String author, int color, long createdTick) {
    public Label {
        if (text == null || !valid(text) || author == null || author.length() > 64
                || author.codePoints().anyMatch(Label::forbidden) || color < 0 || color > 0xffffff) {
            throw new IllegalArgumentException("Invalid label");
        }
    }

    public static final int MAX_LENGTH = 36;
    public static final Codec<Label> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1,1).optionalFieldOf("data_version",1).forGetter(value -> 1),
            Codec.STRING.validate(text -> valid(text) ? DataResult.success(text) : DataResult.error(() -> "Invalid label text"))
                    .fieldOf("text").forGetter(Label::text),
            Codec.STRING.validate(author -> author.length() <= 64 && author.codePoints().noneMatch(Label::forbidden)
                    ? DataResult.success(author) : DataResult.error(() -> "Invalid label author")).fieldOf("author").forGetter(Label::author),
            Codec.intRange(0,0xffffff).fieldOf("color").forGetter(Label::color),
            Codec.LONG.fieldOf("created_tick").forGetter(Label::createdTick)
    ).apply(instance,(version,text,author,color,tick) -> new Label(text,author,color,tick)));

    public static boolean valid(String text) {
        return !text.isBlank() && text.codePointCount(0,text.length()) <= MAX_LENGTH
                && text.codePoints().noneMatch(Label::forbidden);
    }

    private static boolean forbidden(int cp) {
        return Character.isISOControl(cp) || switch (Character.getType(cp)) {
            case Character.FORMAT, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR, Character.SURROGATE -> true;
            default -> false;
        };
    }

    public Component component() {
        return (author.isBlank() ? Component.literal(text)
                : Component.translatable("real_label.signed",text,author)).withColor(color);
    }
}
