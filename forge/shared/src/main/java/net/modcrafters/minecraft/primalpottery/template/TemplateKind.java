package net.modcrafters.minecraft.primalpottery.template;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public enum TemplateKind {
    SMALL_RAW("raw_pottery_template", Pottery.Size.SMALL),
    SMALL_BLUEPRINT("pottery_template", Pottery.Size.SMALL),
    LARGE_RAW("large_raw_pottery_template", Pottery.Size.LARGE),
    LARGE_BLUEPRINT("large_pottery_template", Pottery.Size.LARGE);

    public final String id;
    public final Pottery.Size size;

    TemplateKind(String id, Pottery.Size size) {
        this.id = id;
        this.size = size;
    }

    public TemplateKind blueprint() {
        return size == Pottery.Size.SMALL ? SMALL_BLUEPRINT : LARGE_BLUEPRINT;
    }
}
