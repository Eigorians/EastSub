package open.sub.banzaiitems.zerofighter;

import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class
ZeroRenderer {
    private static final float SCALE_VAL = 13.0f;

    public void render(ZeroVehicle fighter) {
        // Controllerで計算済みのPitchを取得（地上なら0、飛行中ならプレイヤー視点になっている）
        float vehicleYaw = fighter.getVehicleYaw();
        float vehiclePitch = fighter.getBase().getLocation().getPitch();

        float targetYawRad = (float) Math.toRadians(-vehicleYaw);

        float targetPitchRad = (float) Math.toRadians(vehiclePitch);

        boolean onGround = fighter.getBase().isOnGround();
        double speed = fighter.getCurrentSpeed();
        if (onGround) {
            targetPitchRad = 0;
        }

        updateDisplay(fighter.getBodyDisplay(), targetYawRad, targetPitchRad);
        updateDisplay(fighter.getPropellerDisplay(), targetYawRad, targetPitchRad);
    }

    private void updateDisplay(ItemDisplay display, float yawRad, float pitchRad) {
        // 回転の合成: Y軸回転(Yaw) をしてから X軸回転(Pitch) を適用
        // Quaternionf().rotationY(yawRad).rotateX(pitchRad) の順序が重要です

        Quaternionf rotation = new Quaternionf()
                .rotationY(yawRad)   // 左右の向き
                .rotateX(pitchRad);  // 上下の傾き

        Transformation t = new Transformation(
                new Vector3f(0, 0, 0),                       // Translation
                rotation,                                     // Left Rotation
                new Vector3f(SCALE_VAL, SCALE_VAL, SCALE_VAL), // Scale
                new Quaternionf()                            // Right Rotation
        );

        display.setTransformation(t);
        display.setInterpolationDuration(1);
        display.setInterpolationDelay(-1);
    }
}