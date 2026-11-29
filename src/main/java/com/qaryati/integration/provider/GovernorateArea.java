package com.qaryati.integration.provider;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The area of a governorate as returned by Nominatim: its bounding box and, when
 * available, its boundary polygon (GeoJSON Polygon or MultiPolygon).
 *
 * <p>Nominatim does not return the governorate in the address of Palestinian
 * villages (only the Oslo area and "West Bank"), so the governorate is checked
 * geographically: a village result is accepted only if its point lies inside
 * this area.
 */
final class GovernorateArea {

    /** A ring is a closed list of [lon, lat] points, as in GeoJSON. */
    private record Ring(List<double[]> points) {
    }

    /** The first ring is the outer border, the others are holes. */
    private record Polygon(Ring outer, List<Ring> holes) {
    }

    private final double minLat;
    private final double maxLat;
    private final double minLon;
    private final double maxLon;
    private final List<Polygon> polygons;

    private GovernorateArea(double minLat, double maxLat, double minLon, double maxLon,
                            List<Polygon> polygons) {
        this.minLat = minLat;
        this.maxLat = maxLat;
        this.minLon = minLon;
        this.maxLon = maxLon;
        this.polygons = polygons;
    }

    /**
     * Builds the area from a Nominatim search result
     * ({@code boundingbox} = [minLat, maxLat, minLon, maxLon], optional {@code geojson}).
     */
    static GovernorateArea fromNominatim(Map<?, ?> result) {
        if (!(result.get("boundingbox") instanceof List<?> box) || box.size() != 4) {
            throw new IllegalArgumentException("Nominatim result has no bounding box");
        }

        return new GovernorateArea(
                toDouble(box.get(0)),
                toDouble(box.get(1)),
                toDouble(box.get(2)),
                toDouble(box.get(3)),
                parsePolygons(result.get("geojson")));
    }

    /** The bounding box in Nominatim's viewbox format: minLon,maxLat,maxLon,minLat. */
    String viewbox() {
        return String.format(Locale.ROOT, "%s,%s,%s,%s", minLon, maxLat, maxLon, minLat);
    }

    boolean hasPolygon() {
        return !polygons.isEmpty();
    }

    boolean contains(double lat, double lon) {
        if (lat < minLat || lat > maxLat || lon < minLon || lon > maxLon) {
            return false;
        }

        if (polygons.isEmpty()) {
            // No polygon available: the bounding box is the best check we have
            return true;
        }

        for (Polygon polygon : polygons) {
            if (inside(polygon.outer(), lat, lon)
                    && polygon.holes().stream().noneMatch(hole -> inside(hole, lat, lon))) {
                return true;
            }
        }
        return false;
    }

    /** Ray casting point-in-polygon test. */
    private static boolean inside(Ring ring, double lat, double lon) {
        List<double[]> p = ring.points();
        boolean inside = false;
        for (int i = 0, j = p.size() - 1; i < p.size(); j = i++) {
            double xi = p.get(i)[0];
            double yi = p.get(i)[1];
            double xj = p.get(j)[0];
            double yj = p.get(j)[1];

            if ((yi > lat) != (yj > lat)
                    && lon < (xj - xi) * (lat - yi) / (yj - yi) + xi) {
                inside = !inside;
            }
        }
        return inside;
    }

    private static List<Polygon> parsePolygons(Object geojson) {
        List<Polygon> result = new ArrayList<>();
        if (!(geojson instanceof Map<?, ?> geometry)
                || !(geometry.get("coordinates") instanceof List<?> coordinates)) {
            return result;
        }

        Object type = geometry.get("type");
        if ("Polygon".equals(type)) {
            addPolygon(result, coordinates);
        } else if ("MultiPolygon".equals(type)) {
            for (Object polygon : coordinates) {
                if (polygon instanceof List<?> rings) {
                    addPolygon(result, rings);
                }
            }
        }
        return result;
    }

    private static void addPolygon(List<Polygon> target, List<?> rings) {
        List<Ring> parsed = new ArrayList<>();
        for (Object ring : rings) {
            if (!(ring instanceof List<?> points)) {
                continue;
            }
            List<double[]> parsedPoints = new ArrayList<>();
            for (Object point : points) {
                if (point instanceof List<?> lonLat && lonLat.size() >= 2) {
                    parsedPoints.add(new double[]{toDouble(lonLat.get(0)), toDouble(lonLat.get(1))});
                }
            }
            if (parsedPoints.size() >= 3) {
                parsed.add(new Ring(parsedPoints));
            }
        }
        if (!parsed.isEmpty()) {
            target.add(new Polygon(parsed.get(0), parsed.subList(1, parsed.size())));
        }
    }

    private static double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(value.toString());
    }
}
