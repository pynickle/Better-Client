package com.euphony.better_client.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.ParseContext;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class ClientWeatherCommandTest {
    private static final class CommandBoxProbe extends CommandBox<ParseContext> {
        private CommandBoxProbe() {
            super(new CommandDispatcher<>());
        }

        static Predicate<PermissionSetSupplier> convert(Predicate<? extends PermissionSetSupplier> predicate) {
            return convertNodePermissionCheck(predicate);
        }
    }

    @Test
    void publicRegisterUsesConvertiblePermissionChecksForEntireTree() {
        CommandDispatcher<PermissionSetSupplier> dispatcher = new CommandDispatcher<>();
        ClientWeatherCommand.register(dispatcher);

        CommandNode<PermissionSetSupplier> root = dispatcher.getRoot().getChild("cweather");
        assertNotNull(root);
        assertInstanceOf(PermissionProviderCheck.class, root.getRequirement());
        assertDoesNotThrow(() -> CommandBoxProbe.convert(root.getRequirement()));
        for (CommandNode<PermissionSetSupplier> child : root.getChildren()) {
            assertDoesNotThrow(() -> CommandBoxProbe.convert(child.getRequirement()), child.getName());
        }
    }

    @Test
    void permissionCheckTracksEnabledFlag() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        CommandDispatcher<PermissionSetSupplier> dispatcher = new CommandDispatcher<>();
        ClientWeatherCommand.register(dispatcher, enabled::get);

        CommandNode<PermissionSetSupplier> root = dispatcher.getRoot().getChild("cweather");
        assertNotNull(root);

        Predicate<PermissionSetSupplier> convertedRoot = CommandBoxProbe.convert(root.getRequirement());
        PermissionSetSupplier source = () -> PermissionSet.NO_PERMISSIONS;

        assertTrue(root.canUse(source));
        assertTrue(convertedRoot.test(source));

        enabled.set(false);
        assertFalse(root.canUse(source));
        assertFalse(convertedRoot.test(source));
    }
}
