package com.parallelscript;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ParallelScript implements ModInitializer {
    public static final String MODID = "parallelscript";

    public static final SoundEvent BREATHING = registerSound("breathing");

    public static final EntityType<ParallelEntity> PARALLEL = Registry.register(
            Registries.ENTITY_TYPE, new Identifier(MODID, "parallel"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, ParallelEntity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 2.2f))
                    .trackRangeBlocks(96)
                    .fireImmune()
                    .build());

    private static SoundEvent registerSound(String name) {
        Identifier id = new Identifier(MODID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(PARALLEL, ParallelEntity.createAttributes());
        ScareDirector.init();
        ParallelCommand.register();
    }
}
