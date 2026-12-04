package com.gameplay.battle.runner;

import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.action.TargetResolver;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.move.MoveTarget;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.util.List;
import java.util.Random;

public class RandomAIController implements BattleController {

	private final Random random;

	public RandomAIController(Random random) {
		this.random = random;
	}

	public RandomAIController() {
		this(new Random());
	}

	@Override
	public Move chooseMove(BattleTurn turn) {
		List<Move> usable = turn.getBattleUnit().getMoveset().stream()
				.filter(move -> move instanceof CombatMove)
				.filter(turn::canUse)
				.toList();

		return usable.isEmpty() ? null : usable.get(random.nextInt(usable.size()));
	}

	@Override
	public List<BattleUnit> chooseTarget(BattleTurn turn, Move move) {
		BattleUnit user = turn.getBattleUnit();
		TargetResolver resolver = user.getBattleField().getTargetResolver();
		MoveTarget moveTarget = turn.getMoveTarget(move);		//	Theo cấp đã chỉnh (mỗi cấp có target riêng)
		if (!resolver.requireSelection(moveTarget)) {
			return List.of();								//	Tự động (bản thân / cả phe / sân)
		}

		//	Ưu tiên đánh đối thủ nếu chiêu nhắm được đối thủ, không thì chọn trong tầm (vd. hồi cho đồng đội)
		List<BattleUnit> candidates = resolver.candidates(user, moveTarget);
		List<BattleUnit> opponents = candidates.stream().filter(unit -> unit.isAlly() != user.isAlly()).toList();
		List<BattleUnit> pool = opponents.isEmpty() ? candidates : opponents;
		return pool.isEmpty() ? List.of() : List.of(pool.get(random.nextInt(pool.size())));
	}
}
