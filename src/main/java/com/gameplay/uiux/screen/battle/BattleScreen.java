package com.gameplay.uiux.screen.battle;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.action.TargetResolver;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.battle.runner.BattleRunner;
import com.gameplay.battle.runner.PlayerController;
import com.gameplay.battle.runner.RandomAIController;
import com.gameplay.data.masterdata.attribute.move.MoveTarget;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;
import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.core.ScreenManager;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.List;

public class BattleScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants																										*/

	private static final int CARD_WIDTH = 190;
	private static final int CARD_HEIGHT = 96;
	private static final int CARD_GAP = 24;
	private static final int OPPONENT_ROW_Y = 70;
	private static final int ALLY_ROW_Y = 300;
	private static final int MENU_Y_FROM_BOTTOM = 170;

	/*------------------------------------------------------------------------------------------------------------------
	.  Click regions (dựng lại mỗi lần vẽ, onClick tìm vùng trúng)                          */

	private record Region(Rectangle bounds, Runnable action) {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields                                                                               */

	private final ScreenManager screens;
	private final BattleField battleField;
	private final MusicPlayer music;
	private final Function<BattleUnit, String> unitName;
	private final Function<Move, String> moveName;
	private final Runnable onFinish;                            //  Bấm sau khi trận kết thúc
	private String battleTheme;

	private final PlayerController player = new PlayerController();
	private final BattleRunner runner;

	private volatile BattleTurn awaiting;                       //  Lượt đang chờ người chơi chọn (null = đối thủ / đang diễn ra)
	private volatile List<Region> regions = List.of();

	//  Đang chọn mục tiêu: các unit nhắm được + việc làm khi bấm vào một unit
	private List<BattleUnit> targetCandidates = List.of();
	private Consumer<BattleUnit> onTargetPicked;

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor                                                                          							*/

	public BattleScreen(ScreenManager screens, MusicPlayer music, BattleField battleField,
						Function<BattleUnit, String> unitName, Function<Move, String> moveName, Runnable onFinish) {
		this.screens = screens;
		this.music = music;
		this.battleField = battleField;
		this.unitName = unitName;
		this.moveName = moveName;
		this.onFinish = onFinish;

		this.battleTheme = "battle/battle-galar-star-champion";

		this.runner = new BattleRunner(battleField, player, new RandomAIController(new Random()));
		this.player.setDecisionRequestListener(turn -> {
			awaiting = turn;
			screens.requestRepaint();
		});
		this.runner.setTurnStepListener(new BattleRunner.TurnStepListener() {
			@Override
			public void onStepChanged(BattleTurn turn) {
				screens.requestRepaint();
			}
		});
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Lifecycle                                                                            							*/

	@Override
	public void onEnter() {
		Thread thread = new Thread(runner::runToEnd, "battle-runner");     //  Runner chờ người chơi ở luồng riêng
		thread.setDaemon(true);
		thread.start();
		music.play(battleTheme);
	}

	@Override
	public void onExit() {
		if (!battleField.isOver()) {
			player.escape();                                    //  Rời màn giữa trận: dừng luồng runner
		}
		music.stop();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering                                                                            */

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		g.setPaint(new GradientPaint(0, 0, new Color(10, 14, 30), 0, height, new Color(28, 40, 70)));
		g.fillRect(0, 0, width, height);

		List<Region> next = new ArrayList<>();
		BattleTurn turn = awaiting;
		BattleUnit actor = (turn == null) ? null : turn.getBattleUnit();

		paintRow(g, battleField.getOpponents(), OPPONENT_ROW_Y, width, actor, next);
		paintRow(g, battleField.getAllies(), ALLY_ROW_Y, width, actor, next);

		if (battleField.isOver()) {
			paintResult(g, width, height, next);
		} else if (!targetCandidates.isEmpty()) {
			drawText(g, "Chọn mục tiêu (bấm ra ngoài để huỷ)", width / 2, height - MENU_Y_FROM_BOTTOM + 30, 20f, Color.YELLOW, true);
			next.add(new Region(new Rectangle(0, 0, width, height), this::cancelTargeting));   //  Vùng nền: nằm cuối nên xét sau cùng
		} else if (turn != null && actor != null) {
			paintMenu(g, turn, actor, width, height, next);
		} else {
			drawText(g, "Đối thủ đang hành động...", width / 2, height - MENU_Y_FROM_BOTTOM + 30, 20f, new Color(255, 255, 255, 170), true);
		}

		regions = next;
	}

	private void paintRow(Graphics2D g, List<BattleUnit> units, int y, int width, BattleUnit actor, List<Region> next) {
		int total = units.size() * CARD_WIDTH + Math.max(0, units.size() - 1) * CARD_GAP;
		int x = (width - total) / 2;
//		UltimateManager ultimates = battleField.getUltimateManager();

		for (BattleUnit unit : units) {
			Rectangle card = new Rectangle(x, y, CARD_WIDTH, CARD_HEIGHT);
			boolean fainted = unit.isFainted();
			boolean targetable = targetCandidates.contains(unit);

			g.setColor(new Color(20, 26, 52, fainted ? 90 : 190));
			g.fill(new RoundRectangle2D.Float(card.x, card.y, card.width, card.height, 16, 16));
			g.setColor(targetable ? Color.YELLOW : (unit == actor ? new Color(120, 200, 255) : new Color(255, 255, 255, 110)));
			g.setStroke(new BasicStroke(targetable || unit == actor ? 3f : 1.5f));
			g.draw(new RoundRectangle2D.Float(card.x, card.y, card.width, card.height, 16, 16));

			drawText(g, unitName.apply(unit), card.x + 12, card.y + 26, 18f, fainted ? Color.GRAY : Color.WHITE, false);

			int hp = unit.getPartnerPokemon().getCurrentHP();
			int max = Math.max(1, unit.getPartnerPokemon().getMaxHP());
			drawBar(g, card.x + 12, card.y + 38, CARD_WIDTH - 24, 10, hp / (float) max, new Color(90, 220, 120));
			drawText(g, hp + " / " + max, card.x + 12, card.y + 68, 14f, new Color(255, 255, 255, 200), false);

//			var gauge = ultimates.gaugeOf(unit);
//			if (gauge != null && ultimates.hasUltimate(unit)) {
//				drawBar(g, card.x + 12, card.y + 76, CARD_WIDTH - 24, 6, gauge.getPoints() / (float) Math.max(1, gauge.getMaxPoints()), new Color(255, 190, 70));
//				if (ultimates.canUseUltimate(unit)) {
//					Rectangle ult = new Rectangle(card.x + CARD_WIDTH - 62, card.y + 52, 52, 20);
//					drawButton(g, ult, "ULT", new Color(255, 160, 40, 220));
//					next.add(new Region(ult, () -> useUltimate(unit)));
//				}
//			}

			if (targetable) {
				next.add(0, new Region(card, () -> pickTarget(unit)));      //  Ưu tiên hơn vùng nền
			}
			x += CARD_WIDTH + CARD_GAP;
		}
	}

	private void paintMenu(Graphics2D g, BattleTurn turn, BattleUnit actor, int width, int height, List<Region> next) {
		int top = height - MENU_Y_FROM_BOTTOM;
		drawText(g, "Lượt của " + unitName.apply(actor) + "   |   Ether: " + actor.getSyncEther(), 30, top + 14, 18f, Color.WHITE, false);

		int x = 30;
		for (Move move : actor.getMoveset()) {
			Rectangle bounds = new Rectangle(x, top + 30, 190, 48);
			drawButton(g, bounds, moveName.apply(move), new Color(40, 60, 110, 220));
			next.add(new Region(bounds, () -> chooseMove(actor, move)));
			x += 200;
		}

		Rectangle end = new Rectangle(width - 340, top + 100, 150, 40);
		drawButton(g, end, "Kết thúc lượt", new Color(70, 70, 90, 220));
		next.add(new Region(end, () -> {
			if (player.endTurn()) {
				awaiting = null;
			}
		}));

		Rectangle flee = new Rectangle(width - 180, top + 100, 150, 40);
		drawButton(g, flee, "Bỏ chạy", new Color(120, 50, 50, 220));
		next.add(new Region(flee, () -> {
			player.escape();
			awaiting = null;
		}));
	}

	private void paintResult(Graphics2D g, int width, int height, List<Region> next) {
		g.setColor(new Color(0, 0, 0, 160));
		g.fillRect(0, 0, width, height);
		String text = switch (battleField.getResult()) {
			case WIN -> "CHIẾN THẮNG";
			case ESCAPED -> "ĐÃ BỎ CHẠY";
			default -> "THẤT BẠI";
		};
		drawText(g, text, width / 2, height / 2, 52f, Color.WHITE, true);
		drawText(g, "Bấm để tiếp tục", width / 2, height / 2 + 50, 20f, new Color(255, 255, 255, 190), true);
		next.add(new Region(new Rectangle(0, 0, width, height), onFinish));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Actions                                                                              */

	private void chooseMove(BattleUnit actor, Move move) {
		TargetResolver resolver = battleField.getTargetResolver();
		if (move instanceof CombatMove combatMove) {
			MoveTarget moveTarget = combatMove.getMoveTarget(1);                 //  Rank 1 như submit(move, targets) mặc định
			if (resolver.requireSelection(moveTarget)) {
				startTargeting(resolver.candidates(actor, moveTarget), target -> submit(move, List.of(target)));
				return;
			}
		}
		submit(move, List.of());                                                //  Tự chọn mục tiêu / tactic move
	}

	private void submit(Move move, List<BattleUnit> targets) {
		if (player.submit(move, targets)) {
			awaiting = null;
		}
	}

//	private void useUltimate(BattleUnit unit) {
//		UltimateManager ultimates = battleField.getUltimateManager();
//		MoveTarget moveTarget = ultimates.getMoveTarget(unit);
//		if (moveTarget != null && battleField.getTargetResolver().needsSelection(moveTarget)) {
//			startTargeting(ultimates.getCandidates(unit), target -> player.requestUltimate(unit, List.of(target)));
//		} else {
//			player.requestUltimate(unit, List.of());                            //  Tung ở điểm an toàn kế tiếp, kể cả lượt đối thủ
//		}
//	}

	private void startTargeting(List<BattleUnit> candidates, Consumer<BattleUnit> picked) {
		this.targetCandidates = List.copyOf(candidates);
		this.onTargetPicked = picked;
		screens.requestRepaint();
	}

	private void pickTarget(BattleUnit target) {
		Consumer<BattleUnit> picked = onTargetPicked;
		cancelTargeting();
		if (picked != null) {
			picked.accept(target);
		}
	}

	private void cancelTargeting() {
		this.targetCandidates = List.of();
		this.onTargetPicked = null;
		screens.requestRepaint();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Input                                                                                */

	@Override
	public void onClick(int x, int y) {
		for (Region region : regions) {
			if (region.bounds().contains(x, y)) {
				region.action().run();
				screens.requestRepaint();
				return;
			}
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Drawing Helpers																									*/

	private static void drawBar(Graphics2D g, int x, int y, int w, int h, float ratio, Color color) {
		g.setColor(new Color(255, 255, 255, 40));
		g.fillRoundRect(x, y, w, h, h, h);
		g.setColor(color);
		g.fillRoundRect(x, y, Math.round(w * Math.max(0f, Math.min(1f, ratio))), h, h, h);
	}

	private static void drawButton(Graphics2D g, Rectangle b, String label, Color fill) {
		g.setColor(fill);
		g.fillRoundRect(b.x, b.y, b.width, b.height, 12, 12);
		g.setColor(new Color(255, 255, 255, 170));
		g.drawRoundRect(b.x, b.y, b.width, b.height, 12, 12);
		g.setFont(g.getFont().deriveFont(Font.BOLD, 15f));
		FontMetrics fm = g.getFontMetrics();
		g.setColor(Color.WHITE);
		g.drawString(label, b.x + (b.width - fm.stringWidth(label)) / 2, b.y + (b.height - fm.getHeight()) / 2 + fm.getAscent());
	}

	private static void drawText(Graphics2D g, String text, int x, int baseline, float size, Color color, boolean centered) {
		g.setFont(g.getFont().deriveFont(Font.BOLD, size));
		g.setColor(color);
		g.drawString(text, centered ? x - g.getFontMetrics().stringWidth(text) / 2 : x, baseline);
	}
}
