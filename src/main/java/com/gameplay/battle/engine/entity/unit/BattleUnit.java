package com.gameplay.battle.engine.entity.unit;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.actor.TimeActor;
import com.gameplay.battle.engine.entity.turn.step.EndStepResult;
import com.gameplay.battle.engine.entity.unit.action.ActionClock;
import com.gameplay.battle.engine.entity.unit.profile.UnitProfile;
import com.gameplay.data.masterdata.attribute.stat.StatType;
import com.gameplay.data.masterdata.data.config.EnergyConfig;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.unit.phase.StarBattlePhase;
import com.gameplay.data.masterdata.template.unit.phase.StarBattleMode;
import com.gameplay.data.play.collection.ownedstarpartner.OwnedStarPartner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class BattleUnit implements TimeActor {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final String battleId;
	private final int slot;
	private final UnitProfile unitProfile;
	private final boolean isAlly;
	private final BattleTrainer partnerTrainer;
	private final BattlePokemon partnerPokemon;

	private StarBattlePhase currentBattlePhase;
	private StarBattleMode currentBattleMode;

	private final ActionClock actionClock;

	private BattleField battleField;

	private Runnable turnStartStepAction;
	private boolean turnPerformStepSkip;

	private int syncEther;
	private int maxSyncEther;

	private final List<Move> baseMoveset;
	private List<Move> moveset;

	public BattleUnit(int slot, boolean isAlly, UnitProfile unitProfile, List<Move> baseMoveset) {
		this.battleId = ((isAlly) ? "AS_" : "OS_") + String.format("%02d", slot);
		this.slot = slot;
		this.unitProfile = unitProfile;
		this.isAlly = isAlly;
		this.baseMoveset = (baseMoveset == null) ? List.of() : List.copyOf(baseMoveset);

		this.partnerTrainer = (unitProfile.getStarUnit().getPartnerTrainer() == null) ? null :
				new BattleTrainer(this, unitProfile.getStarUnit().getPartnerTrainer(),
										unitProfile.getStarUnit().getAllTacticMoves().stream().toList(),
										this.baseMoveset);
		this.currentBattlePhase = unitProfile.getStarUnit().getPhase();
		this.currentBattleMode = this.currentBattlePhase.getDefaultMode();
		this.partnerPokemon = new BattlePokemon(this, unitProfile.getStarUnit().getPartnerPokemon(), this.currentBattleMode);

		this.actionClock = new ActionClock(() -> this.getPartnerPokemon().getStatTracker().getStat(StatType.SPEED));

		this.maxSyncEther = EnergyConfig.BASE_MAX_SYNC_ETHER;
		this.syncEther = this.maxSyncEther;

		rebuildMoveset();
	}

	public BattleUnit(int slot, UnitProfile unitProfile) {
		boolean category = unitProfile instanceof OwnedStarPartner<?> ownedStarPartner;
		this(slot, category, unitProfile, (category) ? ((OwnedStarPartner<?>) unitProfile).getMoveset() : List.of());
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public String getBattleId() {
		return battleId;
	}

	public int getSlot() {
		return slot;
	}

	public UnitProfile getUnitProfile() {
		return unitProfile;
	}

	public boolean isAlly() {
		return isAlly;
	}

	public BattleTrainer getPartnerTrainer() {
		return partnerTrainer;
	}

	public BattlePokemon getPartnerPokemon() {
		return partnerPokemon;
	}

	@Override
	public boolean isFainted() {
		return partnerPokemon.isFainted();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Action Handler																									*/

	@Override
	public ActionClock getActionClock() {
		return actionClock;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Mode Controller																								*/

	public StarBattleMode getCurrentBattleMode() {
		return currentBattleMode;
	}

	public int changeMode(int mode) {
		if (mode < 0 || mode > this.currentBattlePhase.getAllModes().size()) {
			return 0;
		}

		//	So sánh mode thật chứ không so id: phase mới có thể có mode trùng id với mode của phase cũ
		StarBattleMode targetMode = this.currentBattlePhase.getModeById(mode);
		if (targetMode == null || targetMode == this.currentBattleMode) {
			return 0;
		}

		this.currentBattleMode = targetMode;

		int formChange = this.partnerPokemon.changeForm(this.currentBattleMode.getPokemonForm());

		this.partnerPokemon.getStatTracker().switchBaseStat(this.currentBattleMode.getUnitBaseStat());

		rebuildMoveset();

		return 10 + formChange;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Phase Controller																								*/

	public StarBattlePhase getCurrentBattlePhase() {
		return currentBattlePhase;
	}

	public int changePhase(int phase) {
		if (phase <= 0 || phase == currentBattlePhase.getPhaseOrdinal() || phase > getUnitProfile().getStarUnit().getAllPhases().size()) {
			return 0;
		}

		StarBattlePhase target = getUnitProfile().getStarUnit().getPhaseById(phase);
		return (target == null) ? 0 : applyPhase(target);			//	Không có phase mang id này: giữ nguyên
	}

	private int applyPhase(StarBattlePhase target) {
		this.currentBattlePhase = target;
		int formChange = changeMode(target.getDefaultModeId()) % 10;

		this.partnerPokemon.resetState();

		return 10 + formChange;
	}

	//	Máu về 0: sang phase có ordinal lớn hơn gần nhất; không còn thì false (gục). Không đi qua changePhase nên không bị ràng buộc id liền nhau
	boolean advancePhaseOnDepleted() {
		int currentOrdinal = currentBattlePhase.getPhaseOrdinal();
		StarBattlePhase next = getUnitProfile().getStarUnit().getAllPhases().stream()
				.filter(phase -> phase.getPhaseOrdinal() > currentOrdinal)
				.min(Comparator.comparingInt(StarBattlePhase::getPhaseOrdinal))
				.orElse(null);

		if (next == null) {
			return false;
		}

		applyPhase(next);
		partnerPokemon.restoreForNewPhase();
		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Moveset																											*/

	public List<Move> getMoveset() {
		return moveset;
	}

	private void rebuildMoveset() {
		List<Move> combined = new ArrayList<>(this.currentBattleMode.getMoveset());
		combined.addAll(this.baseMoveset);

		this.moveset = Collections.unmodifiableList(combined);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Battle Field																									*/

	public BattleField getBattleField() {
		return battleField;
	}

	public void enterBattleField(BattleField battleField) {
		this.battleField = battleField;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Action and Perform Step																							*/

	public void setTurnStartStepAction(Runnable action, boolean turnPerformStepSkip) {
		this.turnStartStepAction = action;
		this.turnPerformStepSkip = (action != null) && turnPerformStepSkip;
	}

	public void setTurnStartStepAction(Runnable action) {
		setTurnStartStepAction(action, false);
	}

	public boolean hasTurnStartStepAction() {
		return turnStartStepAction != null;
	}

	public boolean isTurnPerformStepSkip() {
		return hasTurnStartStepAction() && turnPerformStepSkip;
	}

	public boolean runTurnStartStepAction() {
		Runnable action = turnStartStepAction;
		if (action == null) {
			return false;
		}

		turnStartStepAction = null;
		turnPerformStepSkip = false;
		action.run();
		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Sync Ether Tracker																								*/

	public int getSyncEther() {
		return syncEther;
	}

	public int consumeSyncEther(int syncEther) {
		if (syncEther <= 0 || this.syncEther < syncEther) {
			return 0;
		}

		int currentSyncEther = this.syncEther;
		this.syncEther = currentSyncEther - syncEther;

		return syncEther;
	}

	public int restoreSyncEther(int syncEther) {
		if (syncEther <= 0 || this.syncEther == this.maxSyncEther) {
			return 0;
		}

		int currentSyncEther = this.syncEther;
		this.syncEther = Math.min(maxSyncEther, currentSyncEther + syncEther);

		return this.syncEther - currentSyncEther;
	}

	public int getMaxSyncEther() {
		return maxSyncEther;
	}

	public boolean setNewMaxSyncEther(int newMax) {
		if (newMax < 0) {
			return false;
		}
		this.maxSyncEther = newMax;
		return true;
	}

	public boolean modifyMaxSyncEther(int deltaMax) {
		if (deltaMax <= 0) {
			return false;
		}
		this.maxSyncEther += deltaMax;
		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	End Step																										*/

	public EndStepResult endStep(EndStepResult result) {
		partnerPokemon.endStep(result);

		result.setFainted(isFainted());

		return result;
	}

	public EndStepResult endStep() {
		return endStep(new EndStepResult());
	}
}
