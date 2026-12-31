package com.euphony.better_client.mixin.accessor;

import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

@Mixin(PatchedDataComponentMap.class)
public interface PatchedDataComponentMapAccessor {
    @Accessor("patch")
    Reference2ObjectMap<DataComponentType<?>, Optional<?>> better_client$patch();

    @Accessor("copyOnWrite")
    boolean better_client$copyOnWrite();

    @Accessor("copyOnWrite")
    void better_client$setCopyOnWrite(boolean value);
}
