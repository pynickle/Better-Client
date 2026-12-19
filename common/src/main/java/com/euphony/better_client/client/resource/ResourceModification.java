package com.euphony.better_client.client.resource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.ramixin.mixson.Mixson;
import net.ramixin.mixson.MixsonCodecs;
import net.ramixin.mixson.enums.ErrorPolicy;
import net.ramixin.mixson.enums.Lifetime;

import static com.euphony.better_client.BetterClient.config;

// Adapted from https://github.com/pajicadvance/misctweaks/blob/multicutter/src/main/java/me/pajic/misctweaks/mixson/ClientResourceModifications.java
public class ResourceModification {
    public static void init() {
        Mixson.registerEvent(
                MixsonCodecs.JSON_ELEMENT,
                Mixson.DEFAULT_PRIORITY,
                Lifetime.PERSISTENT,
                ErrorPolicy.IGNORE,
                "better_client:lower_shield",
                index -> index.id().getNamespace().equals("minecraft")
                        && index.id().getPath().equals("models/item/shield"),
                context -> {
                    if (!config.enableLowerShield) {
                        return;
                    }
                    JsonElement rootElement = context.getFile();
                    if (rootElement == null || !rootElement.isJsonObject()) {
                        return;
                    }
                    JsonObject root = rootElement.getAsJsonObject();
                    JsonElement displayElement = root.get("display");
                    if (displayElement == null || !displayElement.isJsonObject()) {
                        return;
                    }
                    JsonElement leftHandElement = displayElement.getAsJsonObject().get("firstperson_lefthand");
                    if (leftHandElement == null || !leftHandElement.isJsonObject()) {
                        return;
                    }
                    JsonElement translationElement = leftHandElement.getAsJsonObject().get("translation");
                    if (translationElement == null || !translationElement.isJsonArray()) {
                        return;
                    }
                    JsonArray translation = translationElement.getAsJsonArray();
                    if (translation.size() > 1) {
                        translation.set(1, new JsonPrimitive(config.shieldOffset));
                    }
                });
    }
}
