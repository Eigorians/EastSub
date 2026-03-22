package open.sub.banzaiitems.ouka;

import org.bukkit.Input;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class OukaController {

    // ================= [ 飛行性能の調整設定 ] =================
    private static final double MAX_SPEED = 3.0;       // 最高速度 (デフォルト: 1.5 〜 2.0)
    private static final double ACCEL_POWER = 0.05;    // 加速の鋭さ
    private static final double BRAKE_POWER = 0.02;    // ブレーキ（後退キー）の強さ
    private static final double INERTIA = 0.99;        // 慣性 (1.0に近づくほど減速しにくい)

    private static final float  YAW_SPEED = 3.5f;      // 旋回性能 (左右キーの曲がりやすさ)
    private static final double STALL_SPEED = 0.4;     // 失速速度 (これ以下だと制御不能で落下)
    private static final double GRAVITY_ACCEL = -0.07; // 落下加速度 (毎チック重くなる重力)
    private static final double TERMINAL_VELOCITY = -2.5; // 最大落下速度
    // =======================================================

    public void update(OukaVehicle fighter) {
        Player player = fighter.getPilot();
        Input input = player.getCurrentInput();

        // 落下ダメージ計算をリセット
        player.setFallDistance(0);
        fighter.getBase().setFallDistance(0);

        boolean onGround = fighter.isonGround();

        // --- 1. 推進速度（Speed）の計算 ---
        double speed = fighter.getCurrentSpeed();
        if (input.isForward()) {
            speed += ACCEL_POWER;
        } else if (input.isBackward()) {
            speed -= BRAKE_POWER;
        } else {
            speed *= INERTIA; // 自然減速
        }

        // 速度を 0 〜 MAX_SPEED の範囲に制限
        speed = Math.max(0, Math.min(MAX_SPEED, speed));
        fighter.setCurrentSpeed(speed);

        // --- 2. 旋回（Yaw）の計算 ---
        float currentYaw = fighter.getVehicleYaw();
        if (input.isLeft()) currentYaw -= YAW_SPEED;
        if (input.isRight()) currentYaw += YAW_SPEED;
        fighter.setVehicleYaw(currentYaw);

        // --- 3. ピッチ（Pitch）と失速判定 ---
        float targetPitch;
        if (speed > STALL_SPEED) {
            // 正常飛行：プレイヤーの視線を反映
            targetPitch = player.getLocation().getPitch();
        } else if (!onGround) {
            // 失速状態：機首を強制的に下げ、墜落感を演出
            float currentPitch = fighter.getBase().getLocation().getPitch();
            targetPitch = Math.min(90, currentPitch + 5.0f);
        } else {
            // 地上：水平
            targetPitch = 0;
        }

        // --- 4. 移動ベクトルの合成 ---
        double yawRad = Math.toRadians(currentYaw);
        double pitchRad = Math.toRadians(targetPitch);

        Vector velocity = new Vector(
                -Math.sin(yawRad) * Math.cos(pitchRad),
                -Math.sin(pitchRad),
                Math.cos(yawRad) * Math.cos(pitchRad)
        ).multiply(speed);

        // --- 5. 垂直加速度（落下）の計算 ---
        if (!onGround) {
            if (speed < STALL_SPEED) {
                double currentYV = fighter.getBase().getVelocity().getY();
                double newYV = Math.max(TERMINAL_VELOCITY, currentYV + GRAVITY_ACCEL);
                velocity.setY(newYV);
            }
        } else {
            if (velocity.getY() < 0) velocity.setY(0);
        }

        // --- 6. サウンド演出 ---
        if (fighter.getBase().getTicksLived() % 2 == 0) {
            float pitch;
            float volume = 0.3f;

            if (speed < STALL_SPEED && !onGround) {
                pitch = 0.5f;
                volume = 1.2f; // 警告音
            } else {
                // 速度に応じて音程を 0.6 〜 1.8 くらいで変化させる
                pitch = 0.6f + (float)(speed / MAX_SPEED) * 1.2f;
            }
            if(speed > 1.5) {
                player.getWorld().playSound(fighter.getBase().getLocation(), Sound.ITEM_ELYTRA_FLYING, volume, pitch);
            }
        }

        // --- 7. 衝突検知（レイキャスト） ---
        if (speed > 0.2) {
            var rayTrace = fighter.getBase().getWorld().rayTraceBlocks(
                    fighter.getBase().getLocation(),
                    velocity.clone().normalize(),
                    speed * 1.5 // 進行方向の少し先を予測
            );

            if (rayTrace != null && rayTrace.getHitBlock() != null) {
                fighter.remove(); // 衝突時に消去（爆発処理へ）
                return;
            }
        }

        // --- 8. 最終適用と接地判定 ---
        fighter.getBase().setVelocity(velocity);

        float currentPitch = fighter.getBase().getPitch();
        if (fighter.isonGround()) {
            // 地面に付いた瞬間の角度差を計算
            float pitchDiff = Math.abs(currentPitch - 0);

            if (pitchDiff > 20.0f) {
                // 角度が急すぎると爆発（墜落）
                fighter.remove();
            } else {
                // 安全なら水平に戻して地上滑走
                fighter.getBase().setRotation(fighter.getBase().getYaw(), 0);
            }
        } else {
            // 空中ならターゲットピッチを適用
            fighter.getBase().setRotation(fighter.getBase().getYaw(), targetPitch);
        }
    }
}