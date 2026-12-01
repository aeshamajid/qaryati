package com.qaryati.integration.provider;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GovernorateAreaTest {

    private static List<List<Double>> square(double minLon, double minLat, double maxLon, double maxLat) {
        return List.of(
                List.of(minLon, minLat), List.of(maxLon, minLat),
                List.of(maxLon, maxLat), List.of(minLon, maxLat),
                List.of(minLon, minLat));
    }

    @Test
    void pointInsidePolygonButOutsideHoleIsContained() {
        GovernorateArea area = GovernorateArea.fromNominatim(Map.of(
                "boundingbox", List.of("0", "10", "0", "10"),
                "geojson", Map.of(
                        "type", "Polygon",
                        "coordinates", List.of(square(0, 0, 10, 10), square(4, 4, 6, 6)))));

        assertThat(area.hasPolygon()).isTrue();
        assertThat(area.contains(2, 2)).isTrue();
        assertThat(area.contains(5, 5)).as("inside the hole").isFalse();
        assertThat(area.contains(11, 5)).as("outside the box").isFalse();
    }

    @Test
    void pointInsideBoxButOutsideAnLShapedBoundaryIsRejected() {
        // L shape: the top-right corner of the bounding box is outside the governorate
        GovernorateArea area = GovernorateArea.fromNominatim(Map.of(
                "boundingbox", List.of("0", "10", "0", "10"),
                "geojson", Map.of(
                        "type", "Polygon",
                        "coordinates", List.of(List.of(
                                List.of(0.0, 0.0), List.of(10.0, 0.0), List.of(10.0, 5.0),
                                List.of(5.0, 5.0), List.of(5.0, 10.0), List.of(0.0, 10.0),
                                List.of(0.0, 0.0))))));

        assertThat(area.contains(2, 8)).isTrue();
        assertThat(area.contains(8, 8)).isFalse();
    }

    @Test
    void multiPolygonContainsPointsOfEveryPart() {
        GovernorateArea area = GovernorateArea.fromNominatim(Map.of(
                "boundingbox", List.of("0", "10", "0", "10"),
                "geojson", Map.of(
                        "type", "MultiPolygon",
                        "coordinates", List.of(
                                List.of(square(0, 0, 2, 2)),
                                List.of(square(8, 8, 10, 10))))));

        assertThat(area.contains(1, 1)).isTrue();
        assertThat(area.contains(9, 9)).isTrue();
        assertThat(area.contains(5, 5)).isFalse();
    }

    @Test
    void withoutPolygonTheBoundingBoxIsUsed() {
        GovernorateArea area = GovernorateArea.fromNominatim(Map.of(
                "boundingbox", List.of("32.05", "32.33", "35.13", "35.48")));

        assertThat(area.hasPolygon()).isFalse();
        assertThat(area.contains(32.2, 35.2)).isTrue();
        assertThat(area.contains(31.9, 35.25)).isFalse();
        assertThat(area.viewbox()).isEqualTo("35.13,32.33,35.48,32.05");
    }

    @Test
    void resultWithoutBoundingBoxIsRejected() {
        assertThatThrownBy(() -> GovernorateArea.fromNominatim(Map.of("category", "boundary")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
