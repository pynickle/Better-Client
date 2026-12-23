package com.euphony.better_client.client.events;

import com.euphony.better_client.utils.mc.ChatMentionUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

import static com.euphony.better_client.BetterClient.config;

public class BeautifiedChatEvent {
    public static final String VANILLA_FORMAT = "(?i)^<[a-z0-9_]{3,16}>\\s.+$";
    private static final Pattern VANILLA_FORMAT_PATTERN = Pattern.compile(VANILLA_FORMAT);
    private static final Pattern OWN_TIMESTAMP_TEXT_PATTERN = Pattern.compile("^\\[\\d{2}:\\d{2}:\\d{2}\\] $");
    private static final Pattern OWN_TIMESTAMP_HOVER_PATTERN =
            Pattern.compile("^\\d{4}/\\d{2}/\\d{2} \\d{2}:\\d{2}:\\d{2}\\nUTC.*$");
    private static final DateTimeFormatter SHORT_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("'['HH:mm:ss']' ", Locale.ROOT);
    private static final DateTimeFormatter FULL_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss", Locale.ROOT);

    public static MutableComponent createTimestampComponent(ZonedDateTime now, int color) {
        String shortTimestamp = now.format(SHORT_TIME_FORMATTER);
        String fullDateTimeText = now.format(FULL_DATE_TIME_FORMATTER) + "\nUTC" + now.getOffset();
        HoverEvent hoverEvent = new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(fullDateTimeText));
        return Component.literal(shortTimestamp)
                .withColor(color)
                .withStyle(style -> style.withHoverEvent(hoverEvent));
    }

    public static boolean isOwnTimestampComponent(Component component) {
        if (component == null || !component.getSiblings().isEmpty()) {
            return false;
        }
        if (!(component.getContents() instanceof PlainTextContents.LiteralContents(String text))) {
            return false;
        }
        if (!OWN_TIMESTAMP_TEXT_PATTERN.matcher(text).matches()) {
            return false;
        }
        HoverEvent hoverEvent = component.getStyle().getHoverEvent();
        if (hoverEvent == null) {
            return false;
        }
        Component hover = hoverEvent.getValue(HoverEvent.Action.SHOW_TEXT);
        return hover != null && OWN_TIMESTAMP_HOVER_PATTERN.matcher(hover.getString()).matches();
    }

    public static Component processMessage(Component message) {
        if (config.enableTimeStamp && VANILLA_FORMAT_PATTERN.matcher(message.getString()).matches()) {
            MutableComponent timestampedOutput = Component.empty();
            timestampedOutput.append(createTimestampComponent(ZonedDateTime.now(), config.timeStampColor));
            timestampedOutput.append(message);
            message = timestampedOutput;
        }

        if (config.enableChatMentionAutocomplete && ChatMentionUtils.isAvailableInCurrentSession()) {
            return ChatMentionUtils.colorMentions(message, config.chatMentionColor);
        }
        return message;
    }
}
