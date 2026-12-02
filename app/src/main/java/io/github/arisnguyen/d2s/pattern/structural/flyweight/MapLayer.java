package io.github.arisnguyen.d2s.pattern.structural.flyweight;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;

/**
 * Client: a map layer that stores markers and obtains every style through the injected
 * {@link MarkerStyleFactory}, so markers with the same look share one style instance.
 *
 * <p>Not thread-safe for mutation; build the layer on one thread, then share it read-only.
 */
public final class MapLayer {

    private final MarkerStyleFactory styles;
    private final List<Marker> markers = new ArrayList<>();
    private long nextId = 1;

    public MapLayer(MarkerStyleFactory styles) {
        this.styles = Objects.requireNonNull(styles, "styles must not be null");
    }

    /** Adds a marker, reusing the shared style for (category, color, sizePx). */
    public Marker add(double lat, double lon, String label, String category, String color, int sizePx) {
        var marker = new Marker(nextId++, lat, lon, label, styles.styleFor(category, color, sizePx));
        markers.add(marker);
        return marker;
    }

    /** Immutable snapshot of all markers. */
    public List<Marker> markers() {
        return List.copyOf(markers);
    }

    /** Markers inside the inclusive bounding box, e.g. for the visible viewport. */
    public List<Marker> inBounds(double minLat, double minLon, double maxLat, double maxLon) {
        return markers.stream()
                .filter(m -> m.lat() >= minLat && m.lat() <= maxLat && m.lon() >= minLon && m.lon() <= maxLon)
                .toList();
    }

    /** Number of distinct style <i>instances</i> referenced by this layer (identity based). */
    public int distinctStyleInstances() {
        var seen = new IdentityHashMap<MarkerStyle, Boolean>();
        markers.forEach(m -> seen.put(m.style(), Boolean.TRUE));
        return seen.size();
    }
}
