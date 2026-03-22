package open.sub.banzaiitems.zerofighter;

import org.bukkit.Input;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class ZeroController {
    private static final double STALL_SPEED = 0.4; // これ以下だと失速開始
    private static final double GRAVITY_ACCEL = -0.07; // 毎チック加算される重力加速度
    private static final double TERMINAL_VELOCITY = -2.5; // 落下速度の限界（速すぎ防止）

    public void update(ZeroVehicle fighter) {
        Player player = fighter.getPilot();
        Input input = player.getCurrentInput();

        // 落下ダメージ無効化のためのリセット
        player.setFallDistance(0);
        fighter.getBase().setFallDistance(0);

        boolean onGround = fighter.isonGround();


        // --- 1. 推進速度（Speed）の計算 ---
        double speed = fighter.getCurrentSpeed();
        if (input.isForward()) speed += 0.03;
        else if (input.isBackward()) speed -= 0.03;
        else speed *= 0.98; // 自然減速

        speed = Math.max(0, Math.min(1.5, speed));
        fighter.setCurrentSpeed(speed);

        // --- 2. 旋回（Yaw）の計算 ---
        float currentYaw = fighter.getVehicleYaw();
        if (input.isLeft()) currentYaw -= 3.5;
        if (input.isRight()) currentYaw += 3.5;
        fighter.setVehicleYaw(currentYaw);

        // --- 3. ピッチ（Pitch）と失速判定 ---
        float targetPitch;
        if (speed > STALL_SPEED) {
            // 正常飛行：プレイヤーの視線を反映
            targetPitch = player.getLocation().getPitch();
        } else if (!onGround) {
            // 【失速状態】機首を強制的に下げ、墜落感を演出
            float currentPitch = fighter.getBase().getLocation().getPitch();
            targetPitch = Math.min(90, currentPitch + 5.0f);
        } else {
            // 地上：水平
            targetPitch = 0;
        }

        // --- 4. ベクトル（移動方向）の合成 ---
        double yawRad = Math.toRadians(currentYaw);
        double pitchRad = Math.toRadians(targetPitch);

        // 基本となる推進ベクトル（前進する力）
        Vector velocity = new Vector(
                -Math.sin(yawRad) * Math.cos(pitchRad),
                -Math.sin(pitchRad),
                Math.cos(yawRad) * Math.cos(pitchRad)
        ).multiply(speed);

        // --- 5. 墜落エネルギー（垂直加速度）の計算 ---
        if (!onGround) {
            if (speed < STALL_SPEED) {
                // 現時点のエンティティの垂直速度（Y）を取得
                double currentYV = fighter.getBase().getVelocity().getY();

                // 重力加速度を加算（前のチックよりさらに速く落ちる）
                double newYV = currentYV + GRAVITY_ACCEL;

                // 限界速度を超えないように制限
                if (newYV < TERMINAL_VELOCITY) newYV = TERMINAL_VELOCITY;

                // 最終的なベクトルのY成分を、加速した落下速度で上書き
                velocity.setY(newYV);
            }
        } else {
            // 着地している場合は垂直速度をリセット
            if (velocity.getY() < 0) velocity.setY(0);
        }

        if (fighter.getBase().getTicksLived() % 2 == 0) { // 負荷軽減のため2回に1回
            float pitch;
            float volume = 0.8f;

            if (speed < STALL_SPEED && !onGround) {
                // 失速時：低く不安定な音
                pitch = 0.5f;
                volume = 1.2f; // 警告の意味を込めて少し大きく
            } else {
                // 通常時：速度に応じて音程を上げる (0.5 〜 2.0 の範囲にマッピング)
                // 例: speed 0.0 -> pitch 0.6 / speed 1.5 -> pitch 1.8
                pitch = 0.6f + (float)(speed / 1.5) * 1.2f;
            }

            // プレイヤー本人と周囲に聞こえるように再生
            player.getWorld().playSound(
                    fighter.getBase().getLocation(),
                    Sound.ENTITY_MINECART_RIDING, // 候補1: 汎用的な走行音
                    // org.bukkit.Sound.ENTITY_ELYTRA_FLYING, // 候補2: 風切り音に近い
                    volume,
                    pitch
            );
            player.getWorld().playSound(fighter.getBase().getLocation(), Sound.ENTITY_HAPPY_GHAST_RIDING, volume, pitch);
        }
        float currentPitch = fighter.getBase().getPitch();

        if (speed > 0.2) { // ある程度速度が出ている時だけ判定
            // 現在地から進行方向（velocity）に向けてレイを飛ばす
            // 距離は speed * 1.5 程度にすると、次の瞬間ぶつかる距離を検知できる
            var rayTrace = fighter.getBase().getWorld().rayTraceBlocks(
                    fighter.getBase().getLocation(),
                    velocity.clone().normalize(),
                    speed * 1.5
            );

            if (rayTrace != null && rayTrace.getHitBlock() != null) {
                fighter.remove();
                return; // 爆発したので以降の処理は不要
            }
        }
        // 最終的な適用
        fighter.getBase().setVelocity(velocity);
        if(fighter.isonGround()){
            // 2. 地面に付いた瞬間の角度の「幅（差分）」を計算
            // Math.abs は絶対値（マイナスをプラスにする）を返す関数です
            float pitchDiff = Math.abs(currentPitch - 0);

            if(pitchDiff > 20.0f) {
                fighter.remove(); // 爆発処理を呼び出す
            } else {
                // 安全な範囲なら水平に戻す
                fighter.getBase().setRotation(fighter.getBase().getYaw(), 0);
            }
        } else {
            fighter.getBase().setRotation(fighter.getBase().getYaw(), targetPitch);
        }
    }
}