package net.blooptank.gratepassthrough.util;

import net.blooptank.gratepassthrough.GratePassthrough;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public class ModTags {

    public static class Entity {
        public static final TagKey<EntityType<?>> PASSTHROUGH_PROJECTILES =
            createTag("passthrough_projectiles");

        private static TagKey<EntityType<?>> createTag(String name) {
            return TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(GratePassthrough.MOD_ID, name));
        }
    }
    
}
