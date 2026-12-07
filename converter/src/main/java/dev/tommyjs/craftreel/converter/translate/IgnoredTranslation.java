package dev.tommyjs.craftreel.converter.translate;

import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.track.EntityTypeHandle;
import org.jetbrains.annotations.NotNull;

public final class IgnoredTranslation extends EntityTranslation {

    public IgnoredTranslation(@NotNull TranslationContext context, @NotNull EntityTypeHandle type) {
        super(context, type);
    }

    @Override
    protected void translate(@NotNull EntityUpdate update) {
    }

}
