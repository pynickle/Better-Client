package com.euphony.better_client.mixin.accessor;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.BiFunction;

@Mixin(EditBox.class)
public interface EditBoxAccessor {
    @Accessor("formatter")
    BiFunction<String, Integer, FormattedCharSequence> better_client$getFormatter();
}
