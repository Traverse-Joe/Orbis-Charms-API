package com.traverse.orbischarms.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAttachment;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.CharmRender;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class CharmRenderSystem extends EntityTickingSystem<EntityStore> {

    private static final String PLAYER_MODEL = "Player";

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(OrbisCharms.getComponentType(), Player.getComponentType(), ModelComponent.getComponentType());
    }

    @Override
    public boolean isParallel(int archetypeChunkSize, int taskCount) {
        return false;
    }

    @Override
    public void tick(float deltaTime, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> commandBuffer) {
        if (!OrbisCharms.hasRenders())
            return;
        CharmInventory inventory = chunk.getComponent(index, OrbisCharms.getComponentType());
        ModelComponent modelComponent = chunk.getComponent(index, ModelComponent.getComponentType());
        if (inventory == null || modelComponent == null)
            return;

        List<CharmRender.CharmAttachment> wantedAttachments = new ArrayList<>();
        Set<String> wantedEffects = new LinkedHashSet<>();
        for (short slot = 0; slot < inventory.getActiveSlotCount(); slot++) {
            ItemStack stack = inventory.getContainer().getItemStack(slot);
            if (ItemStack.isEmpty(stack) || inventory.isBroken(slot))
                continue;
            CharmRender render = OrbisCharms.getRender(stack.getItemId());
            if (render == null)
                continue;
            for (CharmRender.CharmAttachment attachment : render.attachments()) {
                if (!wantedAttachments.contains(attachment))
                    wantedAttachments.add(attachment);
            }
            wantedEffects.addAll(render.effects());
        }

        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        updateAttachments(ref, modelComponent.getModel(), wantedAttachments, commandBuffer);
        updateEffects(ref, store, wantedEffects, commandBuffer);
    }

    private static void updateAttachments(Ref<EntityStore> ref, Model model,
                                          List<CharmRender.CharmAttachment> wanted, CommandBuffer<EntityStore> commandBuffer) {
        if (model == null || PLAYER_MODEL.equals(model.getModelAssetId()))
            return;

        ModelAttachment[] current = model.getAttachments() == null ? new ModelAttachment[0] : model.getAttachments();
        List<ModelAttachment> target = new ArrayList<>();
        for (ModelAttachment attachment : current) {
            if (!OrbisCharms.isRenderAttachment(attachment.getModel(), attachment.getTexture()))
                target.add(attachment);
        }
        for (CharmRender.CharmAttachment attachment : wanted)
            target.add(new ModelAttachment(attachment.model(), attachment.texture(),
                    attachment.gradientSet(), attachment.gradientId(), 1.0));

        if (sameAttachments(current, target))
            return;

        Model updated = new Model(model.getModelAssetId(), model.getScale(), model.getRandomAttachmentIds(),
                target.toArray(ModelAttachment[]::new), model.getBoundingBox(), model.getModel(), model.getTexture(),
                model.getGradientSet(), model.getGradientId(), model.getEyeHeight(), model.getCrouchOffset(),
                model.getSittingOffset(), model.getSleepingOffset(), model.getAnimationSetMap(), model.getCamera(),
                model.getLight(), model.getParticles(), model.getTrails(), model.getPhysicsValues(),
                model.getDetailBoxes(), model.getPhobia(), model.getPhobiaModelAssetId());
        commandBuffer.putComponent(ref, ModelComponent.getComponentType(), new ModelComponent(updated));
    }

    private static boolean sameAttachments(ModelAttachment[] current, List<ModelAttachment> target) {
        if (current.length != target.size())
            return false;
        for (int i = 0; i < current.length; i++) {
            ModelAttachment a = current[i];
            ModelAttachment b = target.get(i);
            if (!Objects.equals(a.getModel(), b.getModel()) || !Objects.equals(a.getTexture(), b.getTexture())
                    || !Objects.equals(a.getGradientSet(), b.getGradientSet())
                    || !Objects.equals(a.getGradientId(), b.getGradientId()))
                return false;
        }
        return true;
    }

    private static void updateEffects(Ref<EntityStore> ref, Store<EntityStore> store, Set<String> wanted,
                                      CommandBuffer<EntityStore> commandBuffer) {
        EffectControllerComponent effects = store.getComponent(ref, EffectControllerComponent.getComponentType());
        if (effects == null)
            return;
        for (String effectId : OrbisCharms.getRenderEffects()) {
            int effectIndex = EntityEffect.getAssetMap().getIndex(effectId);
            EntityEffect effect = EntityEffect.getAssetMap().getAsset(effectId);
            if (effect == null)
                continue;
            boolean active = effects.hasEffect(effectIndex);
            boolean want = wanted.contains(effectId);
            if (want && !active)
                effects.addEffect(ref, effect, commandBuffer);
            else if (!want && active)
                effects.removeEffect(ref, effectIndex, commandBuffer);
        }
    }
}
