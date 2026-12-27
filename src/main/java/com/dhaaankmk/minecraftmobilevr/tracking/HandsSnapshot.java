package com.dhaaankmk.minecraftmobilevr.tracking;

import java.util.List;

public record HandsSnapshot(
        boolean present,
        int session,
        int sequence,
        int fovTimes10,
        List<Uvr1Codec.HandPose> hands,
        long receivedNanos
) {
    public static final HandsSnapshot EMPTY = new HandsSnapshot(false, 0, 0, 0, List.of(), 0L);
}
