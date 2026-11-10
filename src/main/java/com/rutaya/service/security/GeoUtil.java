package com.rutaya.service.security;

/** Cálculo de distancias entre coordenadas (fórmula de haversine), en metros. */
public final class GeoUtil {

    private static final double RADIO_TIERRA_M = 6_371_000.0;

    private GeoUtil() {
    }

    public static double distanciaM(double lat1, double lng1, double lat2, double lng2) {
        double f1 = Math.toRadians(lat1);
        double f2 = Math.toRadians(lat2);
        double df = Math.toRadians(lat2 - lat1);
        double dl = Math.toRadians(lng2 - lng1);
        double a = Math.sin(df / 2) * Math.sin(df / 2)
                + Math.cos(f1) * Math.cos(f2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * RADIO_TIERRA_M * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }
}
