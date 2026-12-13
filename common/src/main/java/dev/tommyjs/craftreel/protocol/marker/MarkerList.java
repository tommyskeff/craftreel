package dev.tommyjs.craftreel.protocol.marker;

import org.jetbrains.annotations.NotNull;

import java.util.List;

public record MarkerList(@NotNull List<Marker> markers) {

    public static final MarkerList EMPTY = new MarkerList(List.of());

    public MarkerList {
        markers = List.copyOf(markers);
    }

}
