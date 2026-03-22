package open.sub.banzaiitems.tank;

import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class TankRenderer {
    private static final float SCALE_VAL = 13.0f;

    public void render(TankVehicle tank) {
        // 現在の目標角度
        float vehicleYaw = tank.getVehicleYaw();
        float targetBodyYaw = -vehicleYaw;
        float targetTurretYaw = -tank.getPilot().getLocation().getYaw();

        // 1. 車体と砲塔の見た目を更新
        updateDisplay(tank.getBodyDisplay(), targetBodyYaw);
        updateDisplay(tank.getTurretDisplay(), targetTurretYaw);

        // 2. 当たり判定（Interaction）をテレポートで追従
        // baseEntity（ArmorStand）の座標を基準にする
        Location followLoc = tank.getBase().getLocation();
        followLoc.setYaw(vehicleYaw); // 車体の向きを適用
        followLoc.setPitch(0);        // 戦車が上下に傾かないなら0

    }

    private void updateDisplay(ItemDisplay display, float yawDegrees) {

        float rad = (float) Math.toRadians(yawDegrees);

        // 新しい変換行列を構築
        Transformation t = new Transformation(
                new Vector3f(0, 0, 0),                       // Translation
                new Quaternionf().rotationY(rad),            // Left Rotation (Yaw)
                new Vector3f(SCALE_VAL, SCALE_VAL, SCALE_VAL), // Scale
                new Quaternionf()                            // Right Rotation
        );

        display.setTransformation(t);
        display.setInterpolationDuration(1);
    }
}