package com.euphony.better_client.client.events;

import com.euphony.better_client.utils.mc.ChatMentionUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

import static com.euphony.better_client.BetterClient.config;

public class BeautifiedChatEvent {
    public static final String VANILLA_FORMAT = "(?i)^<[a-z0-9_]{3,16}>\\s.+$";
    private static final Pattern VANILLA_FORMAT_PATTERN = Pattern.compile(VANILLA_FORMAT);
    private static final DateTimeFormatter SHORT_TIME_FORMATTER = DateTimeFormatter.ofPattern("'['HH:mm:ss']' ");
    private static final DateTimeFormatter FULL_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");

    public static Component processMessage(Component message) {
        if (config.enableTimeStamp && VANILLA_FORMAT_PATTERN.matcher(message.getString()).matches()) {
            MutableComponent timestampedOutput = Component.empty();
            ZonedDateTime now = ZonedDateTime.now();
            String shortTimestamp = now.format(SHORT_TIME_FORMATTER);
            String fullDateTimeText = now.format(FULL_DATE_TIME_FORMATTER) + "\nUTC" + now.getOffset();

            HoverEvent hoverEvent = new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(fullDateTimeText));

            timestampedOutput.append(Component.literal(shortTimestamp)
                    .withColor(config.timeStampColor)
                    .withStyle(style -> style.withHoverEvent(hoverEvent)));
            timestampedOutput.append(message);
            message = timestampedOutput;
        }

        if (config.enableChatMentionAutocomplete && ChatMentionUtils.isAvailableInCurrentSession()) {
            return ChatMentionUtils.colorMentions(message, config.chatMentionColor);
        }
        return message;
    }
}
