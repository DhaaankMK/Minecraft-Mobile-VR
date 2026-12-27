package com.dhaaankmk.minecraftmobilevr.tracking;

/**
 * Converte pose UVR1 ja decodificada em yaw/pitch/roll.
 * O socket nao conhece o jogo; um decoder novo pode substituir este.
 */
public interface PoseDecoder {
    HeadEuler decode(Uvr1Codec.Pose pose, AxisMode mode, int yawSign, int pitchSign, int rollSign);
}
