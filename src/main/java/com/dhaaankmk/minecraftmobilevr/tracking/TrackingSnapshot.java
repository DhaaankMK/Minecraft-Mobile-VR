package com.dhaaankmk.minecraftmobilevr.tracking;

/** Foto imutavel publicada pela thread UDP. A render thread so le. */
public record TrackingSnapshot(
        boolean present,
        int session,
        int sequence,
        long timeMicros,
        HeadEuler euler,
        int calibrationCounter,
        int sensor,
        int precision,
        int requestedHz,
        boolean landscapeInverted,
        long receivedNanos
) {
    public static final TrackingSnapshot EMPTY = new TrackingSnapshot(
            false, 0, 0, 0L, HeadEuler.ZERO, 0, 0, 0, 0, false, 0L
    );
}
