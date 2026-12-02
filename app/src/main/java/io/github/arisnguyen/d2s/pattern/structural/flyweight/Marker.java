package io.github.arisnguyen.d2s.pattern.structural.flyweight;

import java.util.Objects;

/**
 * Context object: the <i>extrinsic</i> state of one marker plus a reference to its shared
 * {@link MarkerStyle}.
 *
 * @param id    unique marker id
 * @param lat   latitude in degrees, -90..90
 * @param lon   longitude in degrees, -180..180
 * @param label text shown next to the marker
 * @param style shared flyweight, obtained from {@link MarkerStyleFactory}
 */
public record Marker(long id, double lat, double lon, String label, MarkerStyle style) {

    public Marker {
        if (lat < -90 || lat > 90) {
            throw new IllegalArgumentException("lat must be within -90..90 but was " + lat);
        }
        if (lon < -180 || lon > 180) {
            throw new IllegalArgumentException("lon must be within -180..180 but was " + lon);
        }
        Objects.requireNonNull(label, "label must not be null");
        Objects.requireNonNull(style, "style must not be null");
    }
}
