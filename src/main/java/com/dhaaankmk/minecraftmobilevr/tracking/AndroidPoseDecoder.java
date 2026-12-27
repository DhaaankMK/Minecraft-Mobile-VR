package com.dhaaankmk.minecraftmobilevr.tracking;

/**
 * Orientacao do celular -> olhar do Minecraft. Mesma conta do BonelabMobileVR.
 * Usa o quaternion BRUTO (mundo: z = cima), assim cima/baixo e inclinacao vem da gravidade
 * e o "reto" e sempre reto. O zero do rumo (esquerda/direita) e feito no CameraController.
 */
public final class AndroidPoseDecoder implements PoseDecoder {
    public static final AndroidPoseDecoder INSTANCE = new AndroidPoseDecoder();

    private AndroidPoseDecoder() {
    }

    @Override
    public HeadEuler decode(Uvr1Codec.Pose pose, AxisMode mode, int yawSign, int pitchSign, int rollSign) {
        boolean flipped = pose.header().landscapeInverted() ^ (mode == AxisMode.INVERTIDO);
        HeadEuler head = toHead(Quat.normalize(pose.q()), flipped);
        return new HeadEuler(head.yawDeg() * yawSign, head.pitchDeg() * pitchSign, head.rollDeg() * rollSign);
    }

    /** yaw + = direita, pitch + = olhar para BAIXO, roll + = cabeca tombada para a direita. */
    static HeadEuler toHead(Quat quat, boolean flipped) {
        double x = quat.x(), y = quat.y(), z = quat.z(), w = quat.w();
        double r00 = 1 - 2 * (y * y + z * z);
        double r10 = 2 * (x * y + z * w);
        double r20 = 2 * (x * z - y * w);
        double fE = -2 * (x * z + y * w);
        double fN = -2 * (y * z - x * w);
        double fU = -(1 - 2 * (x * x + y * y));
        double s = flipped ? -1 : 1;
        double uE = s * r00, uN = s * r10, uU = s * r20;

        // Perto de olhar reto para cima/baixo a "frente" nao tem direcao horizontal
        // (era onde a tela girava 180/360): o rumo passa a vir do "cima" do aparelho.
        double mix = Math.max(0, Math.min(1, (Math.abs(fU) - 0.85) / 0.13));
        double heading = Math.atan2((1 - mix) * fE - mix * fU * uE, (1 - mix) * fN - mix * fU * uN);
        double sh = Math.sin(heading), ch = Math.cos(heading);
        double up = Math.atan2(fU, fE * sh + fN * ch);
        double sideways = uE * ch - uN * sh;
        double upright = -uE * Math.sin(up) * sh - uN * Math.sin(up) * ch + uU * Math.cos(up);

        return new HeadEuler(
                (float) Math.toDegrees(heading),
                (float) -Math.toDegrees(up),
                (float) Math.toDegrees(Math.atan2(sideways, upright)));
    }
}
