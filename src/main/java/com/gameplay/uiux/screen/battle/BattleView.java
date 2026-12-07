package com.gameplay.uiux.screen.battle;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.screen.battle.field.BattleBackground;
import com.gameplay.uiux.screen.battle.hp.BossBar;
import com.gameplay.uiux.screen.battle.hp.HpDisplay;
import com.gameplay.uiux.screen.battle.unit.UnitBadge;
import com.gameplay.uiux.screen.battle.unit.UnitPanel;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

//	Vẽ sân đấu: nền, thanh HP boss ở trên cùng, hàng đối thủ, hàng bên mình. Nhớ vùng bấm của từng unit để chọn mục tiêu
public class BattleView {

	/*------------------------------------------------------------------------------------------------------------------
	.	Hit regions																										*/

	private record Hit(Rectangle bounds, BattleUnit unit) {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleField field;
	private final UnitPanel unitPanel;
	private final BossBar bossBar;
	private final BattleBackground background;                    //	Loại sân đấu

	private final HpDisplay hpDisplay = HpDisplay.smooth();
	private final Map<BattleUnit, Rectangle> lastBounds = new IdentityHashMap<>();    //	Vị trí gần nhất của từng unit (hiệu ứng vẫn vẽ được khi unit vừa biến mất)

	private volatile List<Hit> hits = List.of();                    //	Vùng bấm của lần vẽ gần nhất
	private volatile Set<BattleUnit> highlighted = Set.of();        //	Unit đang được tô viền (mục tiêu chọn được)

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	//	battleTheme: tên theme của sân (vd. stage.getDefaultBattleTheme()); null hoặc không có ảnh thì dùng nền mặc định
	public BattleView(BattleField field, Function<BattleUnit, String> nameOf, String battleTheme) {
		this(field, nameOf, BattleBackground.of(battleTheme));
	}

	//	Truyền thẳng loại nền (vd. nền tự vẽ riêng cho trận boss)
	public BattleView(BattleField field, Function<BattleUnit, String> nameOf, BattleBackground background) {
		this.field = field;
		this.unitPanel = new UnitPanel(nameOf, hpDisplay);
		this.bossBar = new BossBar(nameOf, hpDisplay);
		this.background = (background == null) ? new BattleBackground.Gradient() : background;
	}

	//	Bản cũ (chưa chọn sân): nền mặc định
	public BattleView(BattleField field, Function<BattleUnit, String> nameOf) {
		this(field, nameOf, (BattleBackground) null);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Selection																										*/

	//	Tô viền các unit chọn được làm mục tiêu (rỗng = bỏ tô)
	public void setHighlighted(Collection<BattleUnit> units) {
		this.highlighted = (units == null) ? Set.of() : Set.copyOf(units);
	}

	//	Unit nằm tại (x, y) của lần vẽ gần nhất (panel hoặc thanh boss); null nếu bấm ra ngoài
	public BattleUnit unitAt(int x, int y) {
		for (Hit hit : hits) {
			if (hit.bounds().contains(x, y)) {
				return hit.unit();
			}
		}
		return null;
	}

	//	Vị trí gần nhất của unit trên màn hình (kể cả unit vừa gục / biến mất); null nếu chưa từng vẽ
	public Rectangle boundsOf(BattleUnit unit) {
		return lastBounds.get(unit);
	}

	//	Còn thanh HP đang chạy dở không (để màn hình biết cần vẽ tiếp)
	public boolean isAnimating() {
		return hpDisplay.isAnimating();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, int width, int height) {
		hpDisplay.tick();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		background.paint(g, width, height);

		List<Hit> next = new ArrayList<>();

		//	Boss (từ MONARCH): thanh HP riêng lớn ở trên cùng, hàng đối thủ lùi xuống dưới các thanh đó
		int bossBottom = paintBossBars(g, width, next);
		paintRow(g, field.getOpponents(), width, bossBottom + 24, next);            //	Đối thủ: hàng trên
		paintRow(g, field.getAllies(), width, height - UnitPanel.HEIGHT - 150, next);    //	Bên mình: hàng dưới, chừa chỗ cho menu chiêu

		g.setStroke(new BasicStroke(3f));
		g.setColor(Color.YELLOW);
		for (Hit hit : next) {
			if (highlighted.contains(hit.unit())) {
				Rectangle r = hit.bounds();
				g.drawRoundRect(r.x - 3, r.y - 3, r.width + 6, r.height + 6, 18, 18);
			}
		}
		g.setStroke(new BasicStroke(1f));

		for (Hit hit : next) {
			lastBounds.put(hit.unit(), hit.bounds());
		}
		hits = next;
	}

	//	Vẽ thanh HP của các boss còn sống, xếp chồng từ trên xuống; trả về y ngay dưới thanh cuối
	private int paintBossBars(Graphics2D g, int width, List<Hit> out) {
		int w = width - 240;
		int y = 16;
		for (BattleUnit unit : field.getActiveOpponents()) {
			if (UnitBadge.isBoss(unit)) {
				bossBar.paint(g, unit, 120, y, w);
				out.add(new Hit(new Rectangle(120, y, w, BossBar.HEIGHT - 6), unit));
				y += BossBar.HEIGHT;
			}
		}
		return y;
	}

	//	Xếp các unit thành một hàng, căn giữa theo chiều ngang, theo thứ tự slot. Boss đã có BossBar nên không có panel trong hàng
	private void paintRow(Graphics2D g, List<BattleUnit> allUnits, int width, int y, List<Hit> out) {
		List<BattleUnit> units = allUnits.stream().filter(u -> !UnitBadge.hasOwnHpBar(u)).toList();
		int gap = 16;
		int total = units.size() * UnitPanel.WIDTH + Math.max(0, units.size() - 1) * gap;
		int x = (width - total) / 2;

		for (BattleUnit unit : units) {
			unitPanel.paint(g, unit, x, y);
			out.add(new Hit(new Rectangle(x, y, UnitPanel.WIDTH, UnitPanel.HEIGHT), unit));
			x += UnitPanel.WIDTH + gap;
		}
	}
}