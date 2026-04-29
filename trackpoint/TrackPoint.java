package trackpoint;

/**
 * Immutable record of a single GPS track point from the Garmin export.
 *
 * Field order in the source JSON (matches Lab 3 instructions):
 *   0  Garmin timestamp (seconds since 1989-12-31 UTC) — add GARMIN_TO_UNIX_OFFSET for Unix epoch
 *   1  Cumulative distance from start of ride (m)
 *   2  Heart rate (bpm)
 *   3  Speed (m/s)
 *   4  Altitude (m)
 *   5  Latitude (deg)
 *   6  Longitude (deg)
 *   7  Power (W)
 *   8  Cadence (rpm)
 *   9  Temperature (degC)
 *  10  Radar array — list of [distanceBehindM, approachSpeedMs] pairs
 */
public final class TrackPoint {

    public static final long GARMIN_TO_UNIX_OFFSET = 631_065_600L;

    public final long garminTimestamp;
    public final double distanceMeters;
    public final int heartRate;
    public final double speedMs;
    public final double altitudeMeters;
    public final double latitude;
    public final double longitude;
    public final int powerWatts;
    public final int cadenceRpm;
    public final double temperatureC;
    public final int[][] radarHits;
    public final int sourceDay;

    public TrackPoint(long garminTimestamp,
                      double distanceMeters,
                      int heartRate,
                      double speedMs,
                      double altitudeMeters,
                      double latitude,
                      double longitude,
                      int powerWatts,
                      int cadenceRpm,
                      double temperatureC,
                      int[][] radarHits,
                      int sourceDay) {
        this.garminTimestamp = garminTimestamp;
        this.distanceMeters = distanceMeters;
        this.heartRate = heartRate;
        this.speedMs = speedMs;
        this.altitudeMeters = altitudeMeters;
        this.latitude = latitude;
        this.longitude = longitude;
        this.powerWatts = powerWatts;
        this.cadenceRpm = cadenceRpm;
        this.temperatureC = temperatureC;
        this.radarHits = radarHits;
        this.sourceDay = sourceDay;
    }

    public long unixEpochSeconds() {
        return garminTimestamp + GARMIN_TO_UNIX_OFFSET;
    }

    public double speedMph() {
        return speedMs * 2.23693629;
    }

    public double speedKph() {
        return speedMs * 3.6;
    }
}
