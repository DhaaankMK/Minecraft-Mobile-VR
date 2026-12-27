package com.dhaaankmk.minecraftmobilevr.tracking;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntSupplier;

import com.dhaaankmk.minecraftmobilevr.Config;
import com.dhaaankmk.minecraftmobilevr.MinecraftMobileVR;

public final class TrackingService {
    private static final TrackingService INSTANCE = new TrackingService();
    private static final String PC_NAME = "MinecraftMobileVR";

    private final AtomicReference<TrackingSnapshot> pose = new AtomicReference<>(TrackingSnapshot.EMPTY);
    private final AtomicReference<HandsSnapshot> hands = new AtomicReference<>(HandsSnapshot.EMPTY);
    private final AtomicInteger recenterRequests = new AtomicInteger();
    private final AtomicBoolean handsEnabled = new AtomicBoolean();
    private final PoseFilter filter = new PoseFilter();
    private final SequenceGate poseOrder = new SequenceGate();
    private final SequenceGate handsOrder = new SequenceGate();

    private PoseDecoder decoder = AndroidPoseDecoder.INSTANCE;
    private UdpLoop poseLoop;
    private UdpLoop handsLoop;
    private int poseSession = Integer.MIN_VALUE;
    private int lastCalibrationCounter = -1;
    private boolean calibrationArmed;
    private int loggedDrops;

    private volatile ConnectionState connectionState = ConnectionState.DISCONNECTED;
    private volatile long lastPacketNanos;
    private volatile long packetsSinceConnect;

    private TrackingService() {}

    public static TrackingService get() { return INSTANCE; }

    public void setDecoder(PoseDecoder decoder) {
        this.decoder = decoder == null ? AndroidPoseDecoder.INSTANCE : decoder;
    }

    public TrackingSnapshot pose() { return pose.get(); }
    public HandsSnapshot hands() { return hands.get(); }
    public boolean handsEnabled() { return handsEnabled.get(); }
    public ConnectionState connectionState() { return connectionState; }

    public void setHandsEnabled(boolean enabled) {
        handsEnabled.set(enabled);
        if (!enabled) hands.set(HandsSnapshot.EMPTY);
        restartHandsLoop();
    }

    public boolean consumeRecenter() {
        return recenterRequests.getAndSet(0) > 0;
    }

    /** F10: fecha e reabre sockets, zera sessao. */
    public synchronized void reconnect() {
        MinecraftMobileVR.LOGGER.info("UVR1: reconectando (F10)...");
        shutdownLoopsOnly();
        filter.reset();
        poseOrder.reset();
        handsOrder.reset();
        pose.set(TrackingSnapshot.EMPTY);
        hands.set(HandsSnapshot.EMPTY);
        setConnection(ConnectionState.DISCONNECTED);
        start();
    }

    public synchronized void start() {
        if (poseLoop != null) return;
        filter.applyLevel(Config.SMOOTHING.get());
        poseLoop = new UdpLoop("MinecraftMobileVR-Pose", this::posePort, this::onPoseDatagram);
        poseLoop.start();
        if (handsEnabled.get()) restartHandsLoop();
        MinecraftMobileVR.LOGGER.info("UVR1 escutando pose em UDP 0.0.0.0:{}", posePort());
    }

    public synchronized void onConfigChanged() {
        filter.applyLevel(Config.SMOOTHING.get());
        if (poseLoop != null) poseLoop.requestRebind();
        if (handsLoop != null) handsLoop.requestRebind();
    }

    public synchronized void shutdown() {
        shutdownLoopsOnly();
        pose.set(TrackingSnapshot.EMPTY);
        hands.set(HandsSnapshot.EMPTY);
        filter.reset();
        poseOrder.reset();
        handsOrder.reset();
        calibrationArmed = false;
        lastCalibrationCounter = -1;
        setConnection(ConnectionState.DISCONNECTED);
        MinecraftMobileVR.LOGGER.info("Sockets UVR1 fechados.");
    }

    private void shutdownLoopsOnly() {
        if (poseLoop != null) { poseLoop.close(); poseLoop = null; }
        if (handsLoop != null) { handsLoop.close(); handsLoop = null; }
    }

    /** Chamado no tick do cliente: timeout de sinal e logs de estado. */
    public void tickConnectionWatchdog() {
        if (connectionState == ConnectionState.DISCONNECTED) return;
        long last = lastPacketNanos;
        if (last == 0L) return;
        double age = (System.nanoTime() - last) / 1e9;
        if (age > Config.signalTimeoutSec()) {
            setConnection(ConnectionState.DISCONNECTED);
            MinecraftMobileVR.LOGGER.warn("UVR1: sinal perdido (sem pacotes). Mantendo ultima pose.");
        }
    }

    private synchronized void restartHandsLoop() {
        if (handsLoop != null) { handsLoop.close(); handsLoop = null; }
        handsOrder.reset();
        if (!handsEnabled.get() || poseLoop == null) return;
        handsLoop = new UdpLoop("MinecraftMobileVR-Hands", this::handsPort, this::onHandsDatagram);
        handsLoop.start();
        MinecraftMobileVR.LOGGER.info("Hand tracking: UDP 0.0.0.0:{}", handsPort());
    }

    private int posePort() { return Config.posePort(); }
    private int handsPort() { return Config.handsPort(); }

    private void onPoseDatagram(DatagramSocket socket, DatagramPacket packet) {
        Uvr1Codec.Message message;
        try {
            message = Uvr1Codec.parse(packet.getData(), packet.getLength());
        } catch (RuntimeException ex) {
            logDrop("parse", ex);
            return;
        }
        if (message == null) return;
        if (!Uvr1Codec.targetsThisMod(message.header())) return;
        switch (message) {
            case Uvr1Codec.Pose posePacket -> acceptPose(posePacket);
            case Uvr1Codec.Command command -> {
                if (command.command() == Uvr1Codec.COMMAND_RECENTER) recenterRequests.incrementAndGet();
            }
            case Uvr1Codec.Search search -> replyToSearch(socket, packet, search);
            case Uvr1Codec.Hands ignored -> {}
        }
    }

    private void onHandsDatagram(DatagramSocket socket, DatagramPacket packet) {
        if (!handsEnabled.get()) return;
        Uvr1Codec.Message message = Uvr1Codec.parse(packet.getData(), packet.getLength());
        if (!(message instanceof Uvr1Codec.Hands handsPacket)) return;
        if (!Uvr1Codec.targetsThisMod(handsPacket.header())) return;
        SequenceGate.Accept a = handsOrder.accept(handsPacket.header().session(), handsPacket.header().sequence());
        if (a == SequenceGate.Accept.DROP) return;
        hands.set(new HandsSnapshot(true, handsPacket.header().session(), handsPacket.header().sequence(),
                handsPacket.fovTimes10(), handsPacket.hands(), System.nanoTime()));
    }

    private void acceptPose(Uvr1Codec.Pose posePacket) {
        SequenceGate.Accept accept = poseOrder.accept(posePacket.header().session(), posePacket.header().sequence());
        if (accept == SequenceGate.Accept.DROP) return;

        lastPacketNanos = System.nanoTime();
        if (accept == SequenceGate.Accept.NEW_SESSION) {
            poseSession = posePacket.header().session();
            filter.reset();
            filter.applyLevel(Config.SMOOTHING.get());
            calibrationArmed = false;
            lastCalibrationCounter = -1;
            packetsSinceConnect = 0;
            recenterRequests.incrementAndGet();
            setConnection(ConnectionState.CONNECTING);
            MinecraftMobileVR.LOGGER.info("UVR1: conexao iniciada (sessao {}).", poseSession);
        }

        packetsSinceConnect++;
        if (connectionState == ConnectionState.CONNECTING && packetsSinceConnect >= 8) {
            setConnection(ConnectionState.STABLE);
            MinecraftMobileVR.LOGGER.info("UVR1: conexao estavel ({} pps estimado apos handshake).", packetsSinceConnect);
        } else if (connectionState == ConnectionState.DISCONNECTED) {
            setConnection(ConnectionState.CONNECTING);
            MinecraftMobileVR.LOGGER.info("UVR1: conexao iniciada.");
        }

        HeadEuler decoded = decoder.decode(
                posePacket,
                Config.axisMode(),
                Config.yawSign(),
                Config.pitchSign(),
                Config.rollSign()
        );
        filter.applyLevel(Config.SMOOTHING.get());
        HeadEuler smoothed = filter.push(decoded, 0.05f, Config.PREDICTION_MS.get().floatValue());
        if (!Config.ENABLE_ROLL.get()) {
            smoothed = new HeadEuler(smoothed.yawDeg(), smoothed.pitchDeg(), 0f);
        }

        if (!calibrationArmed) {
            lastCalibrationCounter = posePacket.calibrationCounter();
            calibrationArmed = true;
        } else if (posePacket.calibrationCounter() != lastCalibrationCounter) {
            lastCalibrationCounter = posePacket.calibrationCounter();
            recenterRequests.incrementAndGet();
        }

        pose.set(new TrackingSnapshot(
                true, posePacket.header().session(), posePacket.header().sequence(),
                posePacket.header().timeMicros(), smoothed, posePacket.calibrationCounter(),
                posePacket.sensor(), posePacket.precision(), posePacket.requestedHz(),
                posePacket.header().landscapeInverted(), System.nanoTime()
        ));
    }

    private void setConnection(ConnectionState next) {
        connectionState = next;
    }

    private void replyToSearch(DatagramSocket socket, DatagramPacket packet, Uvr1Codec.Search search) {
        int modules = Uvr1Codec.MODULE_GYRO;
        if (handsEnabled.get()) modules |= Uvr1Codec.MODULE_HANDS;
        byte[] response = Uvr1Codec.discoveryResponse(search, posePort(), handsPort(), modules, PC_NAME);
        try {
            socket.send(new DatagramPacket(response, response.length, packet.getAddress(), packet.getPort()));
        } catch (Exception ex) {
            logDrop("discovery", ex);
        }
    }

    private void logDrop(String reason, Exception ex) {
        int count = ++loggedDrops;
        if (count <= 3 || count % 100 == 0) {
            MinecraftMobileVR.LOGGER.warn("Pacote UVR1 descartado ({}): {}", reason, ex.toString());
        }
    }

    @FunctionalInterface
    private interface PacketHandler {
        void onPacket(DatagramSocket socket, DatagramPacket packet);
    }

    private static final class UdpLoop implements Runnable {
        private final String name;
        private final IntSupplier port;
        private final PacketHandler handler;
        private final AtomicBoolean running = new AtomicBoolean(true);
        private final AtomicBoolean rebind = new AtomicBoolean();
        private volatile DatagramSocket socket;
        private Thread thread;
        private int boundPort = -1;
        private boolean loggedBindFailure;

        private UdpLoop(String name, IntSupplier port, PacketHandler handler) {
            this.name = name;
            this.port = port;
            this.handler = handler;
        }

        void start() {
            thread = new Thread(this, name);
            thread.setDaemon(true);
            thread.start();
        }

        void requestRebind() {
            rebind.set(true);
            DatagramSocket current = socket;
            if (current != null) current.close();
        }

        void close() {
            running.set(false);
            DatagramSocket current = socket;
            if (current != null) current.close();
            Thread t = thread;
            if (t != null) {
                t.interrupt();
                try { t.join(1000L); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        }

        @Override
        public void run() {
            byte[] buffer = new byte[2048];
            while (running.get()) {
                try {
                    ensureBound();
                    DatagramSocket current = socket;
                    if (current == null) { sleepQuiet(1000L); continue; }
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    current.receive(packet);
                    if (!running.get()) break;
                    handler.onPacket(current, packet);
                } catch (SocketTimeoutException ignored) {
                } catch (Exception ex) {
                    if (running.get()) {
                        if (!loggedBindFailure) {
                            MinecraftMobileVR.LOGGER.warn("{} UDP {}: {}", name, port.getAsInt(), ex.toString());
                            loggedBindFailure = true;
                        }
                        closeSocket();
                        sleepQuiet(1000L);
                    }
                }
            }
            closeSocket();
        }

        private void ensureBound() throws SocketException {
            int wanted = port.getAsInt();
            DatagramSocket current = socket;
            if (current != null && !current.isClosed() && boundPort == wanted && !rebind.get()) return;
            closeSocket();
            rebind.set(false);
            DatagramSocket opened = new DatagramSocket(null);
            opened.setReuseAddress(true);
            opened.setSoTimeout(500);
            opened.setReceiveBufferSize(256 * 1024);
            opened.bind(new java.net.InetSocketAddress(wanted));
            socket = opened;
            boundPort = wanted;
            loggedBindFailure = false;
            MinecraftMobileVR.LOGGER.info("{} ligado em {}:{}", name, opened.getLocalAddress(), opened.getLocalPort());
        }

        private void closeSocket() {
            DatagramSocket current = socket;
            socket = null;
            boundPort = -1;
            if (current != null && !current.isClosed()) current.close();
        }

        private static void sleepQuiet(long ms) {
            try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }
}
