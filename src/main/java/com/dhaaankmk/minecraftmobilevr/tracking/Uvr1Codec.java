package com.dhaaankmk.minecraftmobilevr.tracking;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * UVR1, UDP little-endian. Cabecalho fixo de 60 bytes.
 * Versao != 1 ou magic errado: retorna null.
 * Orientacao calibrada = conjugado(qref) * q.
 */
public final class Uvr1Codec {
    public static final int HEADER_SIZE = 60;
    public static final int VERSION = 1;
    public static final int TYPE_POSE = 1;
    public static final int TYPE_HANDS = 2;
    public static final int TYPE_COMMAND = 3;
    public static final int TYPE_SEARCH = 4;
    public static final int TYPE_RESPONSE = 5;
    public static final int POSE_PAYLOAD_SIZE = 40;
    public static final int HAND_STRIDE = 256;
    public static final int MAX_PAYLOAD = 1024;

    public static final int MODULE_GYRO = 1;
    public static final int MODULE_HANDS = 2;
    public static final int MODULE_OVERLAY = 4;
    public static final int FLAG_LANDSCAPE_INVERTED = 1;
    public static final int FLAG_CALIBRATED = 2;
    public static final int COMMAND_RECENTER = 1;

    private Uvr1Codec() {
    }

    public sealed interface Message permits Pose, Hands, Command, Search {
        Header header();
    }

    public record Header(
            int version,
            int type,
            int payloadSize,
            int sequence,
            int session,
            long timeMicros,
            int modules,
            int flags,
            String target
    ) {
        public boolean landscapeInverted() {
            return (flags & FLAG_LANDSCAPE_INVERTED) != 0;
        }

        public boolean appSaysCalibrated() {
            return (flags & FLAG_CALIBRATED) != 0;
        }
    }

    public record Pose(
            Header header,
            Quat q,
            Quat qRef,
            Quat calibrated,
            int calibrationCounter,
            int sensor,
            int precision,
            int requestedHz
    ) implements Message {
    }

    public record HandPose(int side, int confidence, float[] landmarks) {
    }

    public record Hands(Header header, int count, int fovTimes10, List<HandPose> hands) implements Message {
    }

    public record Command(Header header, int command) implements Message {
    }

    public record Search(Header header) implements Message {
    }

    public static Message parse(byte[] data, int length) {
        if (data == null || length < HEADER_SIZE || length > data.length) {
            return null;
        }
        if (data[0] != 'U' || data[1] != 'V' || data[2] != 'R' || data[3] != '1') {
            return null;
        }
        ByteBuffer buffer = ByteBuffer.wrap(data, 0, length).order(ByteOrder.LITTLE_ENDIAN);
        int version = Byte.toUnsignedInt(buffer.get(4));
        if (version != VERSION) {
            return null;
        }
        int type = Byte.toUnsignedInt(buffer.get(5));
        int payloadSize = Short.toUnsignedInt(buffer.getShort(6));
        if (payloadSize > MAX_PAYLOAD || length < HEADER_SIZE + payloadSize) {
            return null;
        }
        int sequence = buffer.getInt(8);
        int session = buffer.getInt(12);
        long timeMicros = buffer.getLong(16);
        int modules = Byte.toUnsignedInt(buffer.get(24));
        int flags = Byte.toUnsignedInt(buffer.get(25));
        int targetLength = Byte.toUnsignedInt(buffer.get(26));
        String target = decodeTarget(data, targetLength);
        Header header = new Header(version, type, payloadSize, sequence, session, timeMicros, modules, flags, target);
        byte[] payload = new byte[payloadSize];
        if (payloadSize > 0) {
            System.arraycopy(data, HEADER_SIZE, payload, 0, payloadSize);
        }
        return switch (type) {
            case TYPE_POSE -> parsePose(header, payload);
            case TYPE_HANDS -> parseHands(header, payload);
            case TYPE_COMMAND -> parseCommand(header, payload);
            case TYPE_SEARCH -> new Search(header);
            default -> null;
        };
    }

    public static boolean targetsThisMod(Header header) {
        if (header == null) {
            return false;
        }
        String target = header.target();
        if (target == null || target.isBlank()) {
            return true;
        }
        String folded = target.trim().toLowerCase();
        return folded.contains("minecraft") || folded.contains("minecraftmobilevr");
    }

    public static byte[] discoveryResponse(Search search, int posePort, int handsPort, int acceptedModules, String pcName) {
        byte[] name = pcName == null ? new byte[0] : pcName.getBytes(StandardCharsets.UTF_8);
        if (name.length > 255) {
            byte[] trimmed = new byte[255];
            System.arraycopy(name, 0, trimmed, 0, 255);
            name = trimmed;
        }
        int payloadSize = 2 + 2 + 1 + 1 + name.length;
        ByteBuffer out = ByteBuffer.allocate(HEADER_SIZE + payloadSize).order(ByteOrder.LITTLE_ENDIAN);
        out.put((byte) 'U').put((byte) 'V').put((byte) 'R').put((byte) '1');
        out.put((byte) VERSION);
        out.put((byte) TYPE_RESPONSE);
        out.putShort((short) payloadSize);
        out.putInt(search.header().sequence());
        out.putInt(search.header().session());
        out.putLong(search.header().timeMicros());
        out.put((byte) acceptedModules);
        out.put((byte) 0);
        out.put((byte) 0);
        out.put((byte) 0);
        out.put(new byte[32]);
        out.putShort((short) (posePort & 0xFFFF));
        out.putShort((short) (handsPort & 0xFFFF));
        out.put((byte) acceptedModules);
        out.put((byte) name.length);
        out.put(name);
        return out.array();
    }

    private static Pose parsePose(Header header, byte[] payload) {
        if (payload.length < POSE_PAYLOAD_SIZE) {
            return null;
        }
        ByteBuffer buffer = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN);
        Quat q = readQuat(buffer);
        Quat qRef = readQuat(buffer);
        if (!q.isFinite() || !qRef.isFinite() || q.lengthSquared() < 1.0E-8F) {
            return null;
        }
        Quat calibrated = Quat.normalize(Quat.mul(Quat.conjugate(Quat.normalize(qRef)), Quat.normalize(q)));
        int calibrationCounter = Short.toUnsignedInt(buffer.getShort());
        int sensor = Byte.toUnsignedInt(buffer.get());
        int precision = Byte.toUnsignedInt(buffer.get());
        int requestedHz = Short.toUnsignedInt(buffer.getShort());
        return new Pose(header, q, qRef, calibrated, calibrationCounter, sensor, precision, requestedHz);
    }

    private static Hands parseHands(Header header, byte[] payload) {
        if (payload.length < 4) {
            return null;
        }
        ByteBuffer buffer = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN);
        int count = Byte.toUnsignedInt(buffer.get());
        buffer.get();
        int fovTimes10 = Short.toUnsignedInt(buffer.getShort());
        List<HandPose> hands = new ArrayList<>();
        int offset = 4;
        int limit = Math.min(count, 2);
        for (int i = 0; i < limit; i++) {
            if (offset + HAND_STRIDE > payload.length) {
                break;
            }
            int side = Byte.toUnsignedInt(payload[offset]);
            int confidence = Byte.toUnsignedInt(payload[offset + 1]);
            float[] landmarks = new float[63];
            ByteBuffer landmarksBuffer = ByteBuffer.wrap(payload, offset + 4, 252).order(ByteOrder.LITTLE_ENDIAN);
            boolean finite = true;
            for (int k = 0; k < landmarks.length; k++) {
                landmarks[k] = landmarksBuffer.getFloat();
                if (!Float.isFinite(landmarks[k])) {
                    finite = false;
                    break;
                }
            }
            if (finite) {
                hands.add(new HandPose(side, confidence, landmarks));
            }
            offset += HAND_STRIDE;
        }
        return new Hands(header, count, fovTimes10, List.copyOf(hands));
    }

    private static Command parseCommand(Header header, byte[] payload) {
        if (payload.length < 1) {
            return null;
        }
        return new Command(header, Byte.toUnsignedInt(payload[0]));
    }

    private static Quat readQuat(ByteBuffer buffer) {
        return new Quat(buffer.getFloat(), buffer.getFloat(), buffer.getFloat(), buffer.getFloat());
    }

    private static String decodeTarget(byte[] data, int targetLength) {
        int length = Math.min(targetLength, 32);
        int end = 0;
        while (end < length && data[28 + end] != 0) {
            end++;
        }
        if (end == 0) {
            return "";
        }
        return new String(data, 28, end, StandardCharsets.UTF_8).trim();
    }
}
