package io.github.arisnguyen.d2s.pattern.structural.flyweight;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Flyweight: the <i>intrinsic</i>, immutable, shareable part of a map marker - how it looks.
 *
 * <p><b>Problem solved (Flyweight):</b> a map layer may hold hundreds of thousands of markers
 * (restaurants, ATMs, bus stops) but only a handful of distinct looks. Storing the heavy icon
 * data once per look instead of once per marker cuts memory by orders of magnitude.
 *
 * <p><b>Participants:</b> {@code MarkerStyle} (Flyweight), {@link MarkerStyleFactory} (Flyweight
 * Factory, guarantees sharing), {@link Marker} (context holding <i>extrinsic</i> state: id,
 * position, label), {@link MapLayer} (Client).
 *
 * <p><b>When not to use:</b> when objects carry little shared state, when almost every instance is
 * unique (no reuse, only factory overhead), or when the shared state must be mutable. Always obtain
 * instances from the factory; constructing directly defeats sharing.
 *
 * @param category marker category, e.g. {@code "restaurant"}
 * @param color    colour as {@code #RRGGBB}
 * @param sizePx   icon edge length in pixels
 * @param iconSvg  the (potentially large) rendered icon shared by all markers of this style
 */
public record MarkerStyle(String category, String color, int sizePx, String iconSvg) {

    private static final Pattern HEX_COLOR = Pattern.compile("#[0-9A-Fa-f]{6}");

    public MarkerStyle {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("category must not be null or blank");
        }
        Objects.requireNonNull(color, "color must not be null");
        if (!HEX_COLOR.matcher(color).matches()) {
            throw new IllegalArgumentException("color must look like #RRGGBB but was " + color);
        }
        if (sizePx <= 0) {
            throw new IllegalArgumentException("sizePx must be positive but was " + sizePx);
        }
        Objects.requireNonNull(iconSvg, "iconSvg must not be null");
    }

    /** Lookup key identifying a style; the factory builds the heavy icon only on a miss. */
    public record Key(String category, String color, int sizePx) { }
}
