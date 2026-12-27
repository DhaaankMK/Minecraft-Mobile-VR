package com.dhaaankmk.minecraftmobilevr.tracking;

/**
 * Descarta fora de ordem. Sessao nova: seq volta / pausa > 0.5s (port de UdpReceiver).
 */
public final class SequenceGate {
    private boolean hasSession;
    private int session;
    private int sequence;
    private long lastAcceptNanos;
    private static final long GAP_NS = 500_000_000L; // 0.5s

    public enum Accept {
        DROP,
        OK,
        NEW_SESSION
    }

    public Accept accept(int session, int sequence) {
        long now = System.nanoTime();
        if (!hasSession || session != this.session) {
            hasSession = true;
            this.session = session;
            this.sequence = sequence;
            lastAcceptNanos = now;
            return Accept.NEW_SESSION;
        }
        long gap = now - lastAcceptNanos;
        int diff = sequence - this.sequence; // signed wrap ok for small windows
        // sequencia uint no fio; trata como int para diff
        if (gap > GAP_NS || diff < -500) {
            this.sequence = sequence;
            lastAcceptNanos = now;
            return Accept.NEW_SESSION;
        }
        if (Integer.compareUnsigned(sequence, this.sequence) <= 0) {
            return Accept.DROP;
        }
        this.sequence = sequence;
        lastAcceptNanos = now;
        return Accept.OK;
    }

    public void reset() {
        hasSession = false;
        lastAcceptNanos = 0L;
    }
}
