package com.dhaaankmk.minecraftmobilevr.tracking;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class Uvr1SelfTest {
    public static void main(String[] args) {
        int fails = 0;
        fails += assertTrue(Uvr1Codec.parse(new byte[10], 10) == null, "short packet");
        byte[] bad = new byte[60];
        fails += assertTrue(Uvr1Codec.parse(bad, 60) == null, "bad magic");

        byte[] pose = buildPose(Quat.IDENTITY, Quat.IDENTITY, 1);
        Uvr1Codec.Message msg = Uvr1Codec.parse(pose, pose.length);
        fails += assertTrue(msg instanceof Uvr1Codec.Pose, "parse pose");
        if (msg instanceof Uvr1Codec.Pose p) {
            fails += assertTrue(p.calibrated().isFinite(), "calibrated finite");
            HeadEuler e = AndroidPoseDecoder.INSTANCE.decode(p, AxisMode.SHINECON_G10, -1, -1, 1);
            fails += assertTrue(e.isFinite(), "euler finite");
        }

        Uvr1Codec.Search search = new Uvr1Codec.Search(new Uvr1Codec.Header(1, 4, 0, 99, 7, 12345L, 1, 0, ""));
        byte[] resp = Uvr1Codec.discoveryResponse(search, 4242, 4243, 1, "MinecraftMobileVR");
        fails += assertTrue(resp[0] == 'U' && resp[5] == 5, "response type 5");
        fails += assertTrue(ByteBuffer.wrap(resp).order(ByteOrder.LITTLE_ENDIAN).getInt(8) == 99, "echo search id");

        PoseFilter filter = new PoseFilter();
        HeadEuler a = filter.push(new HeadEuler(10, 0, 0), 0.5f, 0.0f);
        HeadEuler b = filter.push(new HeadEuler(10.1f, 0, 0), 0.5f, 0.0f);
        fails += assertTrue(Math.abs(a.yawDeg() - b.yawDeg()) < 1e-3, "deadzone holds");

        if (fails == 0) {
            System.out.println("Uvr1SelfTest OK");
        } else {
            System.err.println("Uvr1SelfTest FAILED: " + fails);
            System.exit(1);
        }
    }

    private static byte[] buildPose(Quat q, Quat qref, int calib) {
        ByteBuffer buf = ByteBuffer.allocate(100).order(ByteOrder.LITTLE_ENDIAN);
        buf.put((byte) 'U').put((byte) 'V').put((byte) 'R').put((byte) '1');
        buf.put((byte) 1).put((byte) 1).putShort((short) 40);
        buf.putInt(1).putInt(1).putLong(0L);
        buf.put((byte) 1).put((byte) 0).put((byte) 0).put((byte) 0);
        buf.put(new byte[32]);
        putQuat(buf, q);
        putQuat(buf, qref);
        buf.putShort((short) calib).put((byte) 1).put((byte) 0).putShort((short) 60).putShort((short) 0);
        return buf.array();
    }

    private static void putQuat(ByteBuffer buf, Quat q) {
        buf.putFloat(q.x()).putFloat(q.y()).putFloat(q.z()).putFloat(q.w());
    }

    private static int assertTrue(boolean cond, String name) {
        if (!cond) {
            System.err.println("FAIL " + name);
            return 1;
        }
        System.out.println("ok " + name);
        return 0;
    }
}
