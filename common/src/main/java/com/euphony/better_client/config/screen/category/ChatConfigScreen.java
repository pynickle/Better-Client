package com.euphony.better_client.config.screen.category;

import com.euphony.better_client.config.Config;
import com.euphony.better_client.config.ConfigUtils;
import com.euphony.better_client.config.option.AutoAdaptMode;
import com.euphony.better_client.config.screen.ChatSeparatorTemplateScreen;
import com.euphony.better_client.service.ChatMessageStackManager;
import com.euphony.better_client.service.MessageStacker;
import dev.isxander.yacl3.api.*;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.awt.*;
import java.util.List;

import static com.euphony.better_client.BetterClient.config;
import static com.euphony.better_client.config.Config.DEFAULTS;
import static com.euphony.better_client.config.screen.YACLConfigScreen.CLIENT_CATEGORY;

public class ChatConfigScreen {
    private static final String BETTER_CHAT_GROUP = "better_chat";
    private static final String MESSAGE_STACKING_GROUP = "message_stacking";
    private static final String TIMESTAMP_GROUP = "timestamp";
    private static final String MENTION_GROUP = "mentions";
    private static final String CHAT_FORMATTER_GROUP = "chat_formatter";

    public static Screen generateScreen(Screen parent) {
        Option<Boolean> enableLongerChatHistoryOpt = ConfigUtils.buildBooleanOption(
                "enableLongerChatHistory",
                DEFAULTS.enableLongerChatHistory,
                () -> config.enableLongerChatHistory,
                newVal -> config.enableLongerChatHistory = newVal);

        Option<Integer> chatMaxMessagesOpt = ConfigUtils.<Integer>getGenericOption("chatMaxMessages")
                .binding(
                        DEFAULTS.chatMaxMessages,
                        () -> config.chatMaxMessages,
                        newVal -> config.chatMaxMessages = newVal)
                .controller(opt -> IntegerFieldControllerBuilder.create(opt)
                        .range(100, Config.MAX_CHAT_MAX_MESSAGES))
                .build();

        Option<Boolean> enableTimeStampOpt = ConfigUtils.buildBooleanOption(
                "enableTimeStamp",
                "chat/timestamp",
                DEFAULTS.enableTimeStamp,
                () -> config.enableTimeStamp,
                newVal -> config.enableTimeStamp = newVal);

        Option<Color> timeStampColorOpt = ConfigUtils.<Color>getGenericOption("timeStampColor")
                .binding(
                        new Color(DEFAULTS.timeStampColor, false),
                        () -> new Color(config.timeStampColor, false),
                        newVal -> config.timeStampColor = newVal.getRGB())
                .controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(false))
                .build();

        Option<Boolean> enableChatMentionAutocompleteOpt = ConfigUtils.buildBooleanOption(
                "enableChatMentionAutocomplete",
                DEFAULTS.enableChatMentionAutocomplete,
                () -> config.enableChatMentionAutocomplete,
                newVal -> config.enableChatMentionAutocomplete = newVal);

        Option<Color> chatMentionColorOpt = ConfigUtils.<Color>getGenericOption("chatMentionColor")
                .binding(
                        new Color(DEFAULTS.chatMentionColor, false),
                        () -> new Color(config.chatMentionColor, false),
                        newVal -> config.chatMentionColor = newVal.getRGB())
                .controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(false))
                .build();

        Option<Boolean> enableChatHistoryRetentionOpt = ConfigUtils.buildBooleanOption(
                "enableChatHistoryRetention",
                DEFAULTS.enableChatHistoryRetention,
                () -> config.enableChatHistoryRetention,
                newVal -> config.enableChatHistoryRetention = newVal);

        Option<Boolean> enablePersistentChatStorageOpt = ConfigUtils.buildBooleanOption(
                "enablePersistentChatStorage",
                DEFAULTS.enablePersistentChatStorage,
                () -> config.enablePersistentChatStorage,
                newVal -> config.enablePersistentChatStorage = newVal);

        ButtonOption chatHistorySeparatorTemplateOpt = ConfigUtils.getButtonOption("chatHistorySeparatorTemplate")
                .action((screen, opt) -> Minecraft.getInstance().gui.setScreen(new ChatSeparatorTemplateScreen(screen)))
                .build();

        Option<AutoAdaptMode> enableMessageStackingOpt = ConfigUtils.<AutoAdaptMode>getGenericOption(
                        "enableMessageStacking")
                .binding(
                        DEFAULTS.enableMessageStacking,
                        () -> config.enableMessageStacking,
                        newVal -> config.enableMessageStacking = newVal)
                .controller(opt -> EnumControllerBuilder.create(opt)
                        .enumClass(AutoAdaptMode.class)
                        .formatValue(ConfigUtils.AUTO_ADAPT_MODE_VALUE_FORMATTER))
                .build();

        Option<Integer> messageStackLookbackWindowOpt = ConfigUtils.<Integer>getGenericOption(
                        "messageStackLookbackWindow")
                .binding(
                        DEFAULTS.messageStackLookbackWindow,
                        () -> config.messageStackLookbackWindow,
                        newVal -> config.messageStackLookbackWindow = newVal)
                .controller(opt -> IntegerFieldControllerBuilder.create(opt)
                        .range(1, MessageStacker.MAX_LOOKBACK_WINDOW))
                .build();

        Option<Integer> messageStackMaxTimeWindowSecondsOpt = ConfigUtils.<Integer>getGenericOption(
                        "messageStackMaxTimeWindowSeconds")
                .binding(
                        DEFAULTS.messageStackMaxTimeWindowSeconds,
                        () -> config.messageStackMaxTimeWindowSeconds,
                        newVal -> config.messageStackMaxTimeWindowSeconds = newVal)
                .controller(opt -> IntegerFieldControllerBuilder.create(opt)
                        .range(0, MessageStacker.MAX_TIME_WINDOW_SECONDS)
                        .formatValue(value -> Component.literal(value + "s")))
                .build();

        Option<String> messageStackCounterTemplateOpt = ConfigUtils.<String>getGenericOption(
                        "messageStackCounterTemplate")
                .binding(
                        DEFAULTS.messageStackCounterTemplate,
                        () -> config.messageStackCounterTemplate,
                        newVal -> config.messageStackCounterTemplate = newVal)
                .controller(StringControllerBuilder::create)
                .build();

        Option<Boolean> enableChatFormatterOpt = ConfigUtils.buildBooleanOption(
                "enableChatFormatter",
                DEFAULTS.enableChatFormatter,
                () -> config.enableChatFormatter,
                newVal -> config.enableChatFormatter = newVal);

        Option<String> posFormatOpt = ConfigUtils.<String>getGenericOption("posFormat")
                .binding(DEFAULTS.posFormat, () -> config.posFormat, newVal -> config.posFormat = newVal)
                .controller(StringControllerBuilder::create)
                .build();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("yacl3.config.better_client:config"))
                .category(ConfigCategory.createBuilder()
                        .name(ConfigUtils.getCategoryName(CLIENT_CATEGORY))
                        .group(OptionGroup.createBuilder()
                                .name(ConfigUtils.getGroupName(CLIENT_CATEGORY, BETTER_CHAT_GROUP))
                                .option(enableLongerChatHistoryOpt)
                                .option(chatMaxMessagesOpt)
                                .option(enableChatHistoryRetentionOpt)
                                .option(enablePersistentChatStorageOpt)
                                .option(chatHistorySeparatorTemplateOpt)
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(ConfigUtils.getGroupName(CLIENT_CATEGORY, MESSAGE_STACKING_GROUP))
                                .options(List.of(
                                        enableMessageStackingOpt,
                                        messageStackLookbackWindowOpt,
                                        messageStackMaxTimeWindowSecondsOpt,
                                        messageStackCounterTemplateOpt))
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(ConfigUtils.getGroupName(CLIENT_CATEGORY, TIMESTAMP_GROUP))
                                .options(List.of(enableTimeStampOpt, timeStampColorOpt))
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(ConfigUtils.getGroupName(CLIENT_CATEGORY, MENTION_GROUP))
                                .options(List.of(enableChatMentionAutocompleteOpt, chatMentionColorOpt))
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(ConfigUtils.getGroupName(CLIENT_CATEGORY, CHAT_FORMATTER_GROUP))
                                .options(List.of(enableChatFormatterOpt, posFormatOpt))
                                .build())
                        .build())
                .save(() -> {
                    config.normalize();
                    Config.save();
                    ChatMessageStackManager.refreshVisibleChat();
                })
                .build()
                .generateScreen(parent);
    }
}
