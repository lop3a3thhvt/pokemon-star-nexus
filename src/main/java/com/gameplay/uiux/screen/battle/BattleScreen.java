package com.gameplay.uiux.screen.battle;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.step.MoveHitResult;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.battle.runner.BattleRunner;
import com.gameplay.battle.runner.PlayerController;
import com.gameplay.battle.runner.RandomAIController;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;
import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.screen.battle.event.BattleEffects;
import com.gameplay.uiux.screen.battle.log.BattleLog;
import com.gameplay.uiux.screen.battle.log.LogPanel;
import com.gameplay.uiux.screen.battle.queue.ActionQueueBar;
import com.gameplay.uiux.screen.battle.queue.ActionQueueView;
import com.gameplay.uiux.screen.battle.result.ResultPanel;
import com.gameplay.uiux.screen.battle.sprite.BattleSprites;
import com.gameplay.uiux.screen.battle.sprite.DefaultMoveAnimationResolver;
import com.gameplay.uiux.screen.battle.sprite.MoveAnimationResolver;
import com.gameplay.uiux.screen.battle.turn.TurnMenu;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;

public class BattleScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final ScreenManager screens;
	private final MusicPlayer music;
	private final BattleField battleField;
	private final Function<BattleUnit, String> unitName;
	private final Runnable onFinish;

	private final BattleView view;
	private final TurnMenu turnMenu;
	private final BattleEffects effects = new BattleEffects();
	private final BattleSprites sprites = new BattleSprites();
	private final MoveAnimationResolver moveAnimations = new DefaultMoveAnimationResolver();	//	Chiêu nào chạy anim nào; đổi nguồn dữ liệu thì thay đối tượng này
	private final Map<BattleUnit, Integer> lastPhase = new HashMap<>();	//	Phase đã thấy của từng unit (phát hiện boss đổi phase)
	private javax.swing.Timer animation;								//	Vẽ liên tục khi có hiệu ứng / thanh HP đang chạy

	private final PlayerController player = new PlayerController();
	private final BattleRunner runner;

	private volatile BattleTurn awaiting;								//	Lượt đang chờ người chơi (null = đối thủ hoặc đang diễn ra)

	//	Đang chọn mục tiêu cho chiêu: chiêu đã bấm + các unit nhắm được (pendingMove null = không ở chế độ chọn)
	private Move pendingMove;
	private List<BattleUnit> targetCandidates = List.of();
	private int targetIndex;											//	Mục tiêu đang chọn bằng bàn phím

	private final BattleLog log = new BattleLog();
	private final LogPanel logPanel = new LogPanel(log);

	private final ResultPanel resultPanel = new ResultPanel();

	private final ActionQueueBar queueBar;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	//	battleTheme: tên theme sân (vd. "grassfield"); null thì nền mặc định
	public BattleScreen(ScreenManager screens, MusicPlayer music, BattleField battleField,
						Function<BattleUnit, String> unitName, Function<Move, String> moveName,
						Runnable onFinish, String battleTheme) {
		this.screens = screens;
		this.music = music;
		this.battleField = battleField;
		this.unitName = unitName;
		this.onFinish = onFinish;

		this.view = new BattleView(battleField, unitName, battleTheme);
		this.turnMenu = new TurnMenu(unitName, moveName, this::onMovePicked, this::endTurn, this::flee);

		checkPhaseChanges();												//	Ghi phase ban đầu để lần sau mới biết đổi

		this.runner = new BattleRunner(battleField, player, new RandomAIController(new Random()));
		this.player.setDecisionRequestListener(turn -> {
			awaiting = turn;
			screens.requestRepaint();
		});
		this.runner.setTurnStepListener(new BattleRunner.TurnStepListener() {
			@Override
			public void onStepChanged(BattleTurn turn) {
				checkPhaseChanges();
				screens.requestRepaint();
			}

			//	Chiêu vừa thực hiện xong: số sát thương hoặc "Trượt!" nổi trên từng mục tiêu
			@Override
			public void onMovePerformed(BattleTurn turn) {
				String actor = unitName.apply(turn.getBattleUnit());
				boolean attacked = false;
				for (MoveHitResult result : turn.getPerformStepResult().getHitResults()) {
					String target = unitName.apply(result.target());
					if (!attacked) {												//	Người ra đòn lao tới mục tiêu đầu tiên
						sprites.onAttack(turn.getBattleUnit(), result.target(), view, moveAnimations.animsOf(turn.getSelectedCombatCommand()));
						attacked = true;
					}
					if (!result.isMiss() && result.damage() > 0) {
						sprites.onHit(result.target());
					}
					if (result.isMiss()) {
						effects.add(result.target(), "Trượt!", new Color(220, 220, 230));
						log.add(actor + " → " + target + ": Trượt!");
					} else if (result.damage() > 0) {
						effects.add(result.target(), "-" + result.damage(), new Color(255, 110, 90));
						log.add(actor + " → " + target + ": -" + result.damage());
					}
				}
				checkPhaseChanges();
				screens.requestRepaint();
			}

//			@Override
//			public void onUltimateUsed(UltimateResult result) {
//				screens.requestRepaint();
//			}
		});

		battleField.setRoundListener((round, total) -> {
			effects.addBanner("Vòng " + round + " / " + total);
			log.add("Vòng " + round + " / " + total + " bắt đầu");
			screens.requestRepaint();
		});

		this.queueBar = new ActionQueueBar(new ActionQueueView(battleField));
	}

	//	Bản cũ (chưa chọn sân): giữ nguyên chữ ký GameApp đang gọi
	public BattleScreen(ScreenManager screens, MusicPlayer music, BattleField battleField,
						Function<BattleUnit, String> unitName, Function<Move, String> moveName, Runnable onFinish) {
		this(screens, music, battleField, unitName, moveName, onFinish, null);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Lifecycle																										*/

	@Override
	public void onEnter() {
		Thread thread = new Thread(runner::runToEnd, "battle-runner");		//	Runner chờ người chơi nên chạy ở luồng riêng
		thread.setDaemon(true);
		thread.start();

		animation = new javax.swing.Timer(33, e -> {
			if (effects.isActive() || view.isAnimating()) {
				screens.requestRepaint();
			}
		});
		animation.start();
	}

	private void flee() {
		cancelTargeting();
		onFinish.run();
	}

	@Override
	public void onExit() {
		if (animation != null) {
			animation.stop();
		}
		if (!battleField.isOver()) {
			player.escape();												//	Rời màn giữa trận: dừng luồng runner
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		view.paint(g, width, height);
		sprites.paint(g, battleField, view);
		effects.paint(g, view, width, height);
		logPanel.paint(g, width - LogPanel.WIDTH - 20, 90);
		queueBar.paint(g, 16, 90, height - TurnMenu.HEIGHT - 110);

		BattleTurn turn = awaiting;
		if (pendingMove != null && turn != null && !battleField.isOver()) {
			previewQueue(turn, pendingMove);
			text(g, "Chọn mục tiêu (bấm ra ngoài để huỷ)", width / 2, height - TurnMenu.HEIGHT + 40, 20f, Color.YELLOW);
		} else if (battleField.isOver()) {
			resultPanel.paint(g, battleField, width, height);
		} else if (turn != null) {
			turnMenu.paint(g, turn, width, height);
			previewQueue(turn, turnMenu.focusedMove());						//	Viền vàng dừng ở chiêu nào thì thanh hành động hiện thứ tự nếu dùng chiêu đó
		} else {
			queueBar.clearPreview();
			text(g, "Đối thủ đang hành động...", width / 2, height - TurnMenu.HEIGHT + 40, 20f, new Color(255, 255, 255, 170));
		}

		g.setFont(g.getFont().deriveFont(Font.PLAIN, 14f));
		g.setColor(new Color(255, 255, 255, 170));
		g.drawString("Esc: thoát", 20, height - 12);
	}

	private static void text(Graphics2D g, String s, int centerX, int baseline, float size, Color color) {
		g.setFont(g.getFont().deriveFont(Font.BOLD, size));
		g.setColor(color);
		g.drawString(s, centerX - g.getFontMetrics().stringWidth(s) / 2, baseline);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Action Queue Preview																							*/

	//	Tốc độ hành động của chiêu, đúng giá trị BattleTurn.selectCombatMove gán vào actionSpeed (theo mastery rank đang chọn).
	//	TacticMove không dùng tốc độ lượt (ra đòn xong vẫn ở lượt này) nên trả NaN: không xem trước, thanh giữ thứ tự hiện tại
	private double speedOf(BattleTurn turn, Move move) {
		return (move instanceof CombatMove combatMove) ? combatMove.getActionSpeed(turn.getMasteryRank(combatMove)) : Double.NaN;
	}

	private void previewQueue(BattleTurn turn, Move move) {
		double speed = (move == null) ? Double.NaN : speedOf(turn, move);
		if (Double.isNaN(speed)) {
			queueBar.clearPreview();
		} else {
			queueBar.showAfter(turn.getBattleUnit(), speed);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Phase																											*/

	//	Unit nào vừa sang phase mới (so với lần trước) thì hiện biểu ngữ; lần đầu chỉ ghi nhận
	private void checkPhaseChanges() {
		synchronized (lastPhase) {
			for (BattleUnit unit : battleField.getActiveOpponents()) {
				int phase = unit.getCurrentBattlePhase().getPhaseOrdinal();
				Integer old = lastPhase.put(unit, phase);
				if (old != null && old != phase) {
					effects.addBanner(unitName.apply(unit) + " - Phase " + phase + "!");
					log.add(unitName.apply(unit) + " sang Phase " + phase + "!");
				}
			}
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Actions																											*/

	//	Chiêu nhắm một mục tiêu thì chuyển sang chế độ chọn mục tiêu; chiêu tự trúng (tất cả / ngẫu nhiên / bản thân) thì ra đòn luôn
	private void onMovePicked(Move move) {
		BattleTurn turn = awaiting;
		if (turn == null) {
			return;
		}

		var resolver = battleField.getTargetResolver();
		var moveTarget = turn.getMoveTarget(move);

		if (!resolver.requireSelection(moveTarget)) {
			submit(move, List.of());
			return;
		}

		List<BattleUnit> candidates = resolver.candidates(turn.getBattleUnit(), moveTarget);
		if (candidates.isEmpty()) {
			return;													//	Không có ai nhắm được
		}

		pendingMove = move;
		targetCandidates = candidates;
		targetIndex = 0;
		view.setHighlighted(candidates);
		screens.requestRepaint();
	}

	private void submit(Move move, List<BattleUnit> targets) {
		cancelTargeting();
		if (player.submit(move, targets)) {
			awaiting = null;										//	Runner nhận rồi: chờ kết quả, đến lượt sau mới hỏi lại
		}
		screens.requestRepaint();
	}

	private void cancelTargeting() {
		pendingMove = null;
		targetCandidates = List.of();
		view.setHighlighted(List.of());
	}

	private void endTurn() {
		cancelTargeting();
		if (player.endTurn()) {
			awaiting = null;
			screens.requestRepaint();
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Keyboard Targeting																								*/

	//	Các mục tiêu nhắm được của một hàng (bên mình / đối thủ), theo thứ tự slot trên sân
	private List<BattleUnit> targetRow(boolean ally) {
		List<BattleUnit> order = ally ? battleField.getAllies() : battleField.getOpponents();
		return order.stream().filter(targetCandidates::contains).toList();
	}

	private void focusTarget(BattleUnit unit) {
		targetIndex = targetCandidates.indexOf(unit);
		view.setHighlighted(List.of(unit));
		screens.requestRepaint();
	}

	//	←/→: đổi mục tiêu trong cùng hàng với mục tiêu đang chọn (vòng lại ở hai đầu)
	private void moveTargetInRow(int step) {
		BattleUnit current = targetCandidates.get(targetIndex);
		List<BattleUnit> row = targetRow(current.isAlly());
		int at = row.indexOf(current);
		if (row.size() > 1 && at >= 0) {
			focusTarget(row.get(Math.floorMod(at + step, row.size())));
		}
	}

	//	↑ sang hàng đối thủ, ↓ sang hàng bên mình: giữ vị trí cột nếu hàng kia đủ unit, không thì lấy unit cuối; hàng kia không có ai nhắm được thì giữ nguyên
	private void moveTargetToRow(boolean toAlly) {
		BattleUnit current = targetCandidates.get(targetIndex);
		if (current.isAlly() == toAlly) {
			return;
		}

		List<BattleUnit> from = targetRow(current.isAlly());
		List<BattleUnit> to = targetRow(toAlly);
		if (to.isEmpty()) {
			return;
		}

		focusTarget(to.get(Math.min(Math.max(0, from.indexOf(current)), to.size() - 1)));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	@Override
	public void onClick(int x, int y) {
		if (battleField.isOver()) {
			onFinish.run();
			return;
		}

		BattleTurn turn = awaiting;
		if (turn == null) {
			return;
		}

		if (pendingMove != null) {									//	Đang chọn mục tiêu: bấm trúng unit nhắm được thì ra đòn, ngoài thì huỷ
			BattleUnit picked = view.unitAt(x, y);
			if (picked != null && targetCandidates.contains(picked)) {
				submit(pendingMove, List.of(picked));
			} else {
				cancelTargeting();
				screens.requestRepaint();
			}
			return;
		}

		turnMenu.onClick(x, y);
	}

	//	Rê chuột: ở menu chiêu thì dời viền vàng theo ô đang rê; đang chọn mục tiêu thì chuyển tiêu điểm sang mục tiêu nhắm được dưới chuột
	@Override
	public void onMouseMove(int x, int y) {
		if (battleField.isOver() || awaiting == null) {
			return;
		}

		if (pendingMove != null) {
			BattleUnit hovered = view.unitAt(x, y);
			if (hovered != null && targetCandidates.contains(hovered) && targetCandidates.get(targetIndex) != hovered) {
				focusTarget(hovered);
			}
			return;
		}

		if (turnMenu.hoverAt(x, y)) {
			screens.requestRepaint();
		}
	}

	@Override
	public void onKey(KeyEvent event) {
		int key = event.getKeyCode();

		if (battleField.isOver()) {
			if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE || key == KeyEvent.VK_ESCAPE) {
				onFinish.run();
			}
			return;
		}

		if (pendingMove != null) {										//	Đang chọn mục tiêu: ←/→ đổi trong hàng, ↑ hàng đối thủ, ↓ hàng bên mình, Enter ra đòn, Esc huỷ
			if (key == KeyEvent.VK_ESCAPE) {
				cancelTargeting();
				screens.requestRepaint();
			} else if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_RIGHT) {
				moveTargetInRow(key == KeyEvent.VK_LEFT ? -1 : 1);
			} else if (key == KeyEvent.VK_UP || key == KeyEvent.VK_DOWN) {
				moveTargetToRow(key == KeyEvent.VK_DOWN);
			} else if (key == KeyEvent.VK_ENTER) {
				submit(pendingMove, List.of(targetCandidates.get(targetIndex)));
			}
			return;
		}

		if (awaiting == null) {											//	Chưa đến lượt bên mình
			if (key == KeyEvent.VK_ESCAPE) {
				onFinish.run();
			}
			return;
		}

		switch (key) {
			case KeyEvent.VK_LEFT -> turnMenu.moveFocus(-1, 0);
			case KeyEvent.VK_RIGHT -> turnMenu.moveFocus(1, 0);
			case KeyEvent.VK_UP -> turnMenu.moveFocus(0, -1);
			case KeyEvent.VK_DOWN -> turnMenu.moveFocus(0, 1);
			case KeyEvent.VK_ENTER -> turnMenu.activateFocused();
			case KeyEvent.VK_Q -> turnMenu.changeRankOfFocused(-1);
			case KeyEvent.VK_W -> turnMenu.changeRankOfFocused(1);
			case KeyEvent.VK_E -> endTurn();
			case KeyEvent.VK_ESCAPE -> onFinish.run();
			default -> {
			}
		}
		screens.requestRepaint();
	}
}