package open.sub.banzaiitems.tank;

import org.bukkit.Input;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class TankController {
    private static final double ACCEL = 0.045;
    private static final double MAX_SPEED = 0.45;
    private static final double FRICTION = 0.90;

    public void update(TankVehicle tank) {
        Player player = tank.getPilot();
        player.setFallDistance(0);
        tank.getBase().setFallDistance(0);

        Input input = player.getCurrentInput();

        // 1. 旋回ロジック (成功例をそのまま適用)
        float turnDir = (input.isRight() ? 1.0f : 0) + (input.isLeft() ? -1.0f : 0);
        boolean isMoving = input.isForward() || input.isBackward();

        if (turnDir != 0) {
            float speedMultiplier = isMoving ? 3.0f : 5.0f;
            float moveDirection = input.isBackward() ? -1.0f : 1.0f;
            // vehicleYawを更新
            float newYaw = tank.getVehicleYaw() + (turnDir * speedMultiplier * (isMoving ? moveDirection : 1.0f));
            tank.setVehicleYaw(newYaw);
        }

        // 2. 加減速ロジック (成功例をそのまま適用)
        double speed = tank.getCurrentSpeed();
        double throttle = (input.isForward() ? 1.0 : 0) + (input.isBackward() ? -1.0 : 0);

        if (throttle != 0) {
            speed += throttle * ACCEL;
        } else {
            speed *= FRICTION;
            if (Math.abs(speed) < 0.01) speed = 0;
        }

        speed = Math.max(-MAX_SPEED * 0.6, Math.min(MAX_SPEED, speed));
        tank.setCurrentSpeed(speed);

        // 3. ベクトル計算と物理適用
        double radians = Math.toRadians(tank.getVehicleYaw());
        Vector velocity = new Vector(-Math.sin(radians), 0, Math.cos(radians)).multiply(speed);

        velocity.setY(tank.getBase().getVelocity().getY()); // 重力

        if (input.isJump() && tank.getBase().isOnGround()) {
            velocity.setY(0.42);
        }

        if (tank.getBase().getTicksLived() % 3 == 0) { // 3チックごとに再生（負荷軽減と音の重なり防止）
            float speeds = (float) Math.abs(tank.getCurrentSpeed());

            // A. エンジン音（アイドリング〜高回転）
            // 止まっていても低音で鳴らし、速度が上がるほどピッチを上げる
            float enginePitch = 0.5f + (speeds / (float)MAX_SPEED) * 0.5f;
            float engineVolume = 0.6f + (speeds / (float)MAX_SPEED) * 0.4f;

            player.getWorld().playSound(
                    tank.getBase().getLocation(),
                    org.bukkit.Sound.ENTITY_MINECART_RIDING, // ゴーという重低音
                    engineVolume,
                    enginePitch
            );

            // B. キャタピラの金属音（移動中のみ）
            if (speed > 0.05) {
                // 0.5チックほどずらして鳴らすと複雑な音に聞こえる
                player.getWorld().playSound(
                        tank.getBase().getLocation(),
                        org.bukkit.Sound.BLOCK_CHAIN_BREAK, // 金属が擦れるような音
                        0.3f,
                        0.5f + (speeds * 0.5f) // 速いほど高い音
                );
            }
        }

// 旋回中の音（超信地旋回の時などに鳴らす）
        if (turnDir != 0 && speed < 0.1) {
            if (tank.getBase().getTicksLived() % 5 == 0) {
                player.getWorld().playSound(
                        tank.getBase().getLocation(),
                        org.bukkit.Sound.BLOCK_IRON_DOOR_OPEN, // ギギギ...という軋み音
                        0.4f,
                        0.5f
                );
            }
        }

        tank.getBase().setVelocity(velocity);

        // 重要：親エンティティの向きも合わせることでガタつきを防止
        tank.getBase().setRotation(tank.getVehicleYaw(), 0);
    }
}