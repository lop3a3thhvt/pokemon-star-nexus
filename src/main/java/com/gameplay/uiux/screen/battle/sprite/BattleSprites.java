package com.gameplay.uiux.screen.battle.sprite;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.screen.battle.BattleView;

import java.awt.*;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

//	Sprite của các unit trên sân: đối thủ đứng dưới panel (quay mặt xuống), bên mình đứng trên panel (quay mặt lên), nên nằm trong khoảng trống giữa hai hàng.
//	onAttack / onHit gọi được từ luồng runner. Unit không có sprite thì bỏ qua (panel vẫn có icon)
public class BattleSprites {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final int VISIBLE_HALF = 24;							//	Nửa chiều cao phần hình thật của sprite (khung 64 còn nhiều chỗ trống), để tính tỉ lệ và chỗ đứng
	private static final int MIN_SCALE = 1;
	private static final int MAX_SCALE = 5;								//	Tăng lên nếu muốn sprite to hơn trên cửa sổ lớn
	private static final int MARGIN = 8;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final SpriteLocator locator;
	private final Map<BattleUnit, UnitSprite> sprites = new IdentityHashMap<>();	//	Giá trị null = unit không có sprite (khỏi tìm lại)

	public BattleSprites(SpriteLocator locator) {
		this.locator = locator;
	}

	public BattleSprites() {
		this(new FormSpriteLocator());
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Events																											*/

	//	attacker vừa ra đòn lên target: chạy lần lượt các anim của chiêu, anim có Hit thì lao tới mục tiêu (nếu khác chính nó)
	public void onAttack(BattleUnit attacker, BattleUnit target, BattleView view, List<String> anims) {
		UnitSprite sprite = spriteOf(attacker);
		if (sprite == null) {
			return;
		}

		Rectangle from = view.boundsOf(attacker);
		Rectangle to = (target == null || target == attacker) ? null : view.boundsOf(target);
		if (from == null || to == null) {
			sprite.playSequence(anims, 0, 0);
			return;
		}
		sprite.playSequence(anims, to.getCenterX() - from.getCenterX(), to.getCenterY() - from.getCenterY());
	}

	public void onHit(BattleUnit unit) {
		UnitSprite sprite = spriteOf(unit);
		if (sprite != null) {
			sprite.play(UnitSprite.HURT);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, BattleField field, BattleView view) {
		int scale = scaleFor(field, view);

		for (BattleUnit unit : field.getUnits()) {
			Rectangle bounds = view.boundsOf(unit);
			UnitSprite sprite = spriteOf(unit);
			if (bounds == null || sprite == null) {
				continue;
			}

			sprite.setFainted(unit.isFainted());

			int half = VISIBLE_HALF * scale;
			int x = bounds.x + bounds.width / 2;
			int y = unit.isAlly() ? bounds.y - MARGIN - half : bounds.y + bounds.height + MARGIN + half;
			sprite.draw(g, x, y, scale);
		}
	}

	//	Tỉ lệ lớn nhất (tới MAX_SCALE) mà hai sprite đứng giữa hai hàng vẫn không đè nhau
	private int scaleFor(BattleField field, BattleView view) {
		int oppBottom = Integer.MIN_VALUE;
		int allyTop = Integer.MAX_VALUE;
		for (BattleUnit unit : field.getUnits()) {
			Rectangle bounds = view.boundsOf(unit);
			if (bounds == null) {
				continue;
			}
			if (unit.isAlly()) {
				allyTop = Math.min(allyTop, bounds.y);
			} else {
				oppBottom = Math.max(oppBottom, bounds.y + bounds.height);
			}
		}

		if (oppBottom == Integer.MIN_VALUE || allyTop == Integer.MAX_VALUE) {
			return 2;
		}
		int room = (allyTop - oppBottom - 4 * MARGIN) / 2;
		return Math.max(MIN_SCALE, Math.min(MAX_SCALE, room / (2 * VISIBLE_HALF)));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Lookup																											*/

	private synchronized UnitSprite spriteOf(BattleUnit unit) {
		if (sprites.containsKey(unit)) {
			return sprites.get(unit);
		}

		UnitSprite sprite = null;
		for (String folder : locator.foldersOf(unit)) {						//	Cái đầu tiên có bộ sprite dùng được
			SpriteSet set = SpriteLibrary.get(folder);
			if (set != null && set.sheet(UnitSprite.IDLE) != null) {
				sprite = new UnitSprite(set, unit.isAlly() ? SpriteSheet.UP : SpriteSheet.DOWN);
				break;
			}
		}
		if (sprite == null) {												//	Gợi ý khi không thấy sprite: in các thư mục đã thử (một lần cho mỗi unit)
			System.out.println("[Sprite] không có sprite cho " + unit.getUnitProfile().getStarUnit().getStarUnitId()
					+ ", đã thử trong assets/: " + locator.foldersOf(unit));
		}
		sprites.put(unit, sprite);
		return sprite;
	}
}