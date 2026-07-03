package com.serverbroadcasts.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Central text-formatting utility for ServerBroadcasts.
 * <p>
 * Every broadcast line can freely mix three formatting styles in the same
 * string:
 * <ul>
 *     <li>Legacy color codes, e.g. {@code &a}, {@code &l}</li>
 *     <li>Legacy hex codes, e.g. {@code &#39FF14}</li>
 *     <li>Native MiniMessage tags, e.g. {@code <gradient:blue:aqua>}, {@code <rainbow>}</li>
 * </ul>
 * This class converts the legacy syntax into the equivalent MiniMessage tags
 * and then hands the whole string to Adventure's {@link MiniMessage} parser,
 * so all three styles resolve correctly regardless of order or combination.
 * <p>
 * This class is stateless and thread-safe; all methods are static.
 */
public final class MessageUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern LEGACY_PATTERN = Pattern.compile("&([0-9a-fk-orA-FK-OR])");

    private static final Map<Character, String> LEGACY_TO_TAG = Map.ofEntries(
            Map.entry('0', "black"),
            Map.entry('1', "dark_blue"),
            Map.entry('2', "dark_green"),
            Map.entry('3', "dark_aqua"),
            Map.entry('4', "dark_red"),
            Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"),
            Map.entry('7', "gray"),
            Map.entry('8', "dark_gray"),
            Map.entry('9', "blue"),
            Map.entry('a', "green"),
            Map.entry('b', "aqua"),
            Map.entry('c', "red"),
            Map.entry('d', "light_purple"),
            Map.entry('e', "yellow"),
            Map.entry('f', "white"),
            Map.entry('k', "obfuscated"),
            Map.entry('l', "bold"),
            Map.entry('m', "strikethrough"),
            Map.entry('n', "underlined"),
            Map.entry('o', "italic"),
            Map.entry('r', "reset")
    );

    private MessageUtil() {
        // Utility class — not instantiable.
    }

    /**
     * Converts legacy {@code &} color codes and {@code &#RRGGBB} hex codes
     * within a string into their equivalent MiniMessage tags, leaving any
     * existing MiniMessage tags untouched.
     *
     * @param input raw string, possibly containing legacy and/or hex codes
     * @return the same string with legacy/hex syntax rewritten as MiniMessage tags
     */
    public static String convertLegacyToMiniMessage(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }

        // Hex codes first, since "&#" would otherwise be partially matched by the legacy pattern.
        String withHexConverted = HEX_PATTERN.matcher(input)
                .replaceAll(match -> "<#" + match.group(1) + ">");

        Matcher legacyMatcher = LEGACY_PATTERN.matcher(withHexConverted);
        StringBuilder builder = new StringBuilder();
        while (legacyMatcher.find()) {
            char code = Character.toLowerCase(legacyMatcher.group(1).charAt(0));
            String tag = LEGACY_TO_TAG.get(code);
            legacyMatcher.appendReplacement(builder, tag != null ? "<" + tag + ">" : "");
        }
        legacyMatcher.appendTail(builder);

        return builder.toString();
    }

    /**
     * Parses a raw config line (legacy, hex, and/or MiniMessage) into a
     * renderable Adventure {@link Component}.
     * <p>
     * If the resulting string contains invalid MiniMessage syntax, parsing
     * falls back to sending the raw text rather than throwing — a broken
     * line in the config should never stop the whole broadcast from sending.
     *
     * @param rawLine the raw, unparsed line from config.yml (placeholders
     *                should already be substituted before calling this)
     * @return a ready-to-send Component
     */
    public static Component parse(String rawLine) {
        if (rawLine == null) {
            return Component.empty();
        }
        String miniMessageReady = convertLegacyToMiniMessage(rawLine);
        try {
            return MINI_MESSAGE.deserialize(miniMessageReady);
        } catch (Exception ex) {
            // Malformed tag somewhere in the config — degrade gracefully instead of
            // breaking the entire scheduled broadcast.
            return Component.text(rawLine);
        }
    }
}
