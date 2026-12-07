package dev.tommyjs.craftreel.converter.translate;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.reel.replay.ReplayListener;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.ReplayUpdate;
import dev.tommyjs.reel.track.EntityTypeHandle;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public final class ReelTranslator implements ReplayListener {

    private final TranslationContext context;
    private final Map<Long, EntityTranslation> entities = new HashMap<>();
    private RuntimeException failure;

    public ReelTranslator(@NotNull TranslationContext context) {
        this.context = context;
    }

    @Override
    public void onUpdate(@NotNull ReplayUpdate update) {
        if (failure != null) {
            return;
        }
        try {
            for (EntityUpdate entity : update.getEntities()) {
                entities.computeIfAbsent(entity.getEntityId(), id -> create(entity.getEntityType())).apply(entity);
            }
            for (long id : update.getRemoved()) {
                EntityTranslation translation = entities.remove(id);
                if (translation != null) {
                    translation.close();
                }
            }
        } catch (RuntimeException exception) {
            failure = exception;
        }
    }

    public void checkFailure() {
        if (failure != null) {
            throw failure;
        }
    }

    private EntityTranslation create(EntityTypeHandle type) {
        if (type.equals(CraftReelProtocol.Entities.RECORDING)) {
            return new IgnoredTranslation(context, type);
        }
        if (type.equals(CraftReelProtocol.Entities.CHUNK_SECTION)) {
            return new SectionTranslation(context);
        }
        if (type.equals(CraftReelProtocol.Entities.ENTITY) || type.equals(CraftReelProtocol.Entities.PLAYER)) {
            return new MobTranslation(context, type);
        }
        return new EntityTranslation(context, type);
    }

}
