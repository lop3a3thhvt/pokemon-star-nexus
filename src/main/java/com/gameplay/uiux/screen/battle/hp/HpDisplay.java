package com.gameplay.uiux.screen.battle.hp;

import com.gameplay.battle.engine.entity.unit.BattleUnit;

import java.util.IdentityHashMap;
import java.util.Map;

//	Tỉ lệ HP đang HIỆN của từng unit: chạy dần về tỉ lệ thật (thanh HP trượt mượt thay vì nhảy). Chỉ dùng trên luồng giao diện
public class HpDisplay {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final float SPEED = 0.9f;							//	Tỉ lệ thanh chạy mỗi giây (đầy -> rỗng mất khoảng 1,1 giây)
	private static final float MAX_STEP_TIME = 0.1f;				//	Chặn bước nhảy khi khung hình bị trễ

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final boolean smooth;
	private final Map<BattleUnit, Float> shown = new IdentityHashMap<>();

	private long lastTick = System.nanoTime();
	private float stepTime;
	private boolean animating;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private HpDisplay(boolean smooth) {
		this.smooth = smooth;
	}

	public static HpDisplay smooth() {
		return new HpDisplay(true);
	}

	//	Không chạy dần: luôn hiện đúng tỉ lệ thật
	public static HpDisplay instant() {
		return new HpDisplay(false);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Frame																											*/

	//	Gọi một lần ở đầu mỗi lần vẽ
	public void tick() {
		long now = System.nanoTime();
		stepTime = Math.min(MAX_STEP_TIME, (now - lastTick) / 1_000_000_000f);
		lastTick = now;
		animating = false;
	}

	//	Còn thanh nào đang chạy dở không (để biết có cần vẽ tiếp)
	public boolean isAnimating() {
		return animating;
	}

	public float ratioOf(BattleUnit unit) {
		int max = unit.getPartnerPokemon().getMaxHP();
		float target = (max <= 0) ? 0f : Math.min(1f, unit.getPartnerPokemon().getCurrentHP() / (float) max);
		if (!smooth) {
			return target;
		}

		Float current = shown.get(unit);
		float value = (current == null) ? target : (current > target
				? Math.max(target, current - SPEED * stepTime)
				: Math.min(target, current + SPEED * stepTime));

		if (value != target) {
			animating = true;
		}
		shown.put(unit, value);
		return value;
	}
}