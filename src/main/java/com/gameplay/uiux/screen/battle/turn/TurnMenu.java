package com.gameplay.uiux.screen.battle.turn;

import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;
import com.gameplay.uiux.widget.button.Button;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

//	Menu lượt của người chơi: tên unit, Ether, các nút chiêu (mờ nếu không dùng được) và nút Kết thúc lượt và nút Bỏ chạy
public class TurnMenu {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int HEIGHT = 170;

	private static final int BUTTON_WIDTH = 190;
	private static final int BUTTON_HEIGHT = 44;
	private static final int GAP = 10;
	private static final int RANK_BOX = 18;							//	Ô nhỏ - / + đổi rank ở góc ô chiêu

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Function<BattleUnit, String> unitName;
	private final Function<Move, String> moveName;
	private final Runnable onEndTurn;
	private final Runnable onFlee;										//	null = không có nút Bỏ chạy
	private final java.util.function.Consumer<Move> onMovePicked;			//	Bước sau: chọn mục tiêu rồi ra đòn

	private int focus = 0;												//	Ô chiêu đang được chọn bằng bàn phím
	private int columns = 1;
	private List<Move> shownMoves = List.of();
	private record RankHit(Rectangle bounds, CombatMove move, int delta) {
	}

	private List<RankHit> rankHits = List.of();							//	Ô - / + của lần vẽ gần nhất
	private List<Rectangle> moveBounds = List.of();						//	Vùng của từng ô chiêu ở lần vẽ gần nhất (để rê chuột)
	private volatile BattleTurn shownTurn;

	private List<Button> buttons = List.of();							//	Chỉ các nút bấm được, dựng lại mỗi lần vẽ

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public TurnMenu(Function<BattleUnit, String> unitName, Function<Move, String> moveName,
					java.util.function.Consumer<Move> onMovePicked, Runnable onEndTurn, Runnable onFlee) {
		this.unitName = unitName;
		this.moveName = moveName;
		this.onMovePicked = onMovePicked;
		this.onEndTurn = onEndTurn;
		this.onFlee = onFlee;
	}

	//	Bản cũ (không có nút Bỏ chạy)
	public TurnMenu(Function<BattleUnit, String> unitName, Function<Move, String> moveName,
					java.util.function.Consumer<Move> onMovePicked, Runnable onEndTurn) {
		this(unitName, moveName, onMovePicked, onEndTurn, null);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, BattleTurn turn, int width, int height) {
		BattleUnit actor = turn.getBattleUnit();
		int top = height - HEIGHT;

		g.setFont(g.getFont().deriveFont(Font.BOLD, 18f));
		g.setColor(Color.WHITE);
		g.drawString("Lượt của " + unitName.apply(actor) + "   |   Ether: " + actor.getSyncEther() + " / " + actor.getMaxSyncEther(), 30, top + 22);

		List<Button> next = new ArrayList<>();
		List<Rectangle> bounds = new ArrayList<>();
		List<RankHit> rank = new ArrayList<>();
		columns = Math.max(1, (width - 60) / (BUTTON_WIDTH + GAP));
		List<Move> moves = actor.getMoveset();
		shownMoves = moves;
		shownTurn = turn;
		focus = Math.max(0, Math.min(focus, moves.size() - 1));

		for (int i = 0; i < moves.size(); i++) {
			Move move = moves.get(i);
			int x = 30 + (i % columns) * (BUTTON_WIDTH + GAP);
			int y = top + 40 + (i / columns) * (BUTTON_HEIGHT + GAP);
			bounds.add(new Rectangle(x, y, BUTTON_WIDTH, BUTTON_HEIGHT));

			Button button = new Button(moveName.apply(move), () -> onMovePicked.accept(move)).setBounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
			button.paint(g);

			if (move instanceof CombatMove combatMove) {
				paintRank(g, turn, combatMove, x, y, rank);
			}

			if (i == focus) {
				g.setStroke(new BasicStroke(3f));
				g.setColor(Color.YELLOW);
				g.drawRoundRect(x - 3, y - 3, BUTTON_WIDTH + 6, BUTTON_HEIGHT + 6, 14, 14);
				g.setStroke(new BasicStroke(1f));
			}

			if (turn.canUse(move)) {
				next.add(button);
			} else {
				g.setColor(new Color(0, 0, 0, 140));								//	Không dùng được: làm mờ và bỏ khỏi vùng bấm
				g.fillRoundRect(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);
			}
		}

		Button end = new Button("Kết thúc lượt", onEndTurn).setBounds(width - 190, top + HEIGHT - 60, 160, 44);
		end.paint(g);
		next.add(end);

		if (onFlee != null) {
			Button flee = new Button("Bỏ chạy", onFlee).setBounds(width - 190 - 160 - GAP, top + HEIGHT - 60, 140, 44);
			flee.paint(g);
			next.add(flee);
		}

		buttons = next;
		moveBounds = bounds;
		rankHits = rank;
	}

	//	Rank hiện tại + chi phí Ether ở góc dưới ô chiêu, kèm ô - / + (mờ nếu không đổi được)
	private void paintRank(Graphics2D g, BattleTurn turn, CombatMove move, int x, int y, List<RankHit> out) {
		int rank = turn.getMasteryRank(move);

		g.setFont(g.getFont().deriveFont(Font.PLAIN, 11f));
		g.setColor(new Color(255, 255, 255, 210));
		g.drawString("Rank " + rank + " · " + move.getSyncEtherCost(rank) + " Ether", x + 8, y + BUTTON_HEIGHT - 6);

		int boxY = y + BUTTON_HEIGHT - RANK_BOX - 3;
		paintRankBox(g, "-", x + BUTTON_WIDTH - 2 * RANK_BOX - 8, boxY, turn.canDecreaseMasteryRank(move));
		paintRankBox(g, "+", x + BUTTON_WIDTH - RANK_BOX - 4, boxY, turn.canIncreaseMasteryRank(move));

		out.add(new RankHit(new Rectangle(x + BUTTON_WIDTH - 2 * RANK_BOX - 8, boxY, RANK_BOX, RANK_BOX), move, -1));
		out.add(new RankHit(new Rectangle(x + BUTTON_WIDTH - RANK_BOX - 4, boxY, RANK_BOX, RANK_BOX), move, 1));
	}

	private static void paintRankBox(Graphics2D g, String label, int x, int y, boolean enabled) {
		g.setColor(new Color(0, 0, 0, enabled ? 150 : 70));
		g.fillRoundRect(x, y, RANK_BOX, RANK_BOX, 6, 6);
		g.setFont(g.getFont().deriveFont(Font.BOLD, 13f));
		g.setColor(new Color(255, 255, 255, enabled ? 235 : 90));
		g.drawString(label, x + (RANK_BOX - g.getFontMetrics().stringWidth(label)) / 2, y + RANK_BOX - 5);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	/*------------------------------------------------------------------------------------------------------------------
	.	Keyboard																										*/

	//	Dời ô chọn: dx sang trái / phải, dy lên / xuống một hàng
	public void moveFocus(int dx, int dy) {
		int target = focus + dx + dy * columns;
		if (target >= 0 && target < shownMoves.size()) {
			focus = target;
		}
	}

	//	Chọn chiêu đang tô viền nếu dùng được; true nếu đã chọn
	public boolean activateFocused() {
		BattleTurn turn = shownTurn;
		if (turn == null || focus < 0 || focus >= shownMoves.size()) {
			return false;
		}

		Move move = shownMoves.get(focus);
		if (!turn.canUse(move)) {
			return false;
		}

		onMovePicked.accept(move);
		return true;
	}

	//	Chiêu đang được tô viền (bằng phím hoặc chuột); null nếu không có
	public Move focusedMove() {
		List<Move> moves = shownMoves;
		return (focus >= 0 && focus < moves.size()) ? moves.get(focus) : null;
	}

	//	Đổi rank của chiêu đang tô viền (delta -1 / +1); true nếu đã đổi. Chiêu chiến thuật không có rank
	public boolean changeRankOfFocused(int delta) {
		BattleTurn turn = shownTurn;
		return turn != null && focusedMove() instanceof CombatMove move && changeRank(turn, move, delta);
	}

	private static boolean changeRank(BattleTurn turn, CombatMove move, int delta) {
		return delta > 0 ? turn.increaseMasteryRank(move) : turn.decreaseMasteryRank(move);
	}

	//	Rê chuột lên một ô chiêu thì dời viền vàng tới đó; true nếu ô chọn đổi (cần vẽ lại)
	public boolean hoverAt(int x, int y) {
		List<Rectangle> bounds = moveBounds;
		for (int i = 0; i < bounds.size(); i++) {
			if (bounds.get(i).contains(x, y)) {
				boolean changed = (focus != i);
				focus = i;
				return changed;
			}
		}
		return false;
	}

	public void endTurn() {
		onEndTurn.run();
	}

	public void flee() {
		if (onFlee != null) {
			onFlee.run();
		}
	}

	//	true nếu bấm trúng một nút
	public boolean onClick(int x, int y) {
		BattleTurn turn = shownTurn;
		for (RankHit hit : rankHits) {									//	Ô - / + nằm trên ô chiêu nên xét trước
			if (hit.bounds().contains(x, y)) {
				if (turn != null) {
					changeRank(turn, hit.move(), hit.delta());
				}
				return true;
			}
		}

		for (Button button : buttons) {
			if (button.click(x, y)) {
				return true;
			}
		}
		return false;
	}
}