package com.euphony.better_client.client.command;

import com.euphony.better_client.service.ClientWeatherHandler;
import com.euphony.better_client.utils.enums.ClientWeather;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.MapCodec;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;

import java.util.function.BooleanSupplier;

import static com.euphony.better_client.BetterClient.config;
import static com.euphony.better_client.utils.mc.ChatUtils.sendClientMsgTranslatable;

public class ClientWeatherCommand {
    public static <S extends PermissionSetSupplier> void register(CommandDispatcher<S> dispatcher) {
        register(dispatcher, () -> config.enableClientWeather);
    }

    static <S extends PermissionSetSupplier> void register(
            CommandDispatcher<S> dispatcher, BooleanSupplier enabledSupplier) {
        PermissionCheck enabledCheck = new PermissionCheck() {
            @Override
            public boolean check(PermissionSet source) {
                return enabledSupplier.getAsBoolean();
            }

            @Override
            public MapCodec<? extends PermissionCheck> codec() {
                throw new UnsupportedOperationException("ClientWeatherCommand permission check is client-only");
            }
        };

        LiteralArgumentBuilder<S> command = LiteralArgumentBuilder.<S>literal("cweather")
                .requires(new PermissionProviderCheck<>(enabledCheck));

        command.then(LiteralArgumentBuilder.<S>literal("off").executes(context -> {
            ClientWeatherHandler.setMode(ClientWeather.OFF);
            sendClientMsgTranslatable("command.cweather.off");
            return 1;
        }));

        command.then(LiteralArgumentBuilder.<S>literal("clear").executes(context -> {
            ClientWeatherHandler.setMode(ClientWeather.CLEAR);
            sendClientMsgTranslatable("command.cweather.clear");
            return 1;
        }));

        command.then(LiteralArgumentBuilder.<S>literal("rain").executes(context -> {
            ClientWeatherHandler.setMode(ClientWeather.RAIN);
            sendClientMsgTranslatable("command.cweather.rain");
            return 1;
        }));

        command.then(LiteralArgumentBuilder.<S>literal("thunder").executes(context -> {
            ClientWeatherHandler.setMode(ClientWeather.THUNDER);
            sendClientMsgTranslatable("command.cweather.thunder");
            return 1;
        }));

        dispatcher.register(command);
    }
}
