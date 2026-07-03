package com.serverbroadcasts.model;

import java.util.List;

/**
 * Represents a single configured broadcast: an internal id used for
 * targeted sending (e.g. {@code /serverbroadcast send <id>}), and the
 * list of raw, unparsed lines that make up the (possibly multi-line)
 * message.
 * <p>
 * Instances are immutable — a new one is created every time the config
 * is (re)loaded by {@link com.serverbroadcasts.manager.BroadcastManager}.
 *
 * @param id    short internal identifier, unique within the config
 * @param lines raw lines as written in config.yml, not yet colorized
 *              or placeholder-resolved
 */
public record BroadcastMessage(String id, List<String> lines) {
}
