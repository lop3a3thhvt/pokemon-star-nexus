package com.gameplay.data.masterdata.data.master.registry.move.starnexus;

import com.gameplay.data.masterdata.data.master.registry.move.MoveRegistry;
import com.gameplay.data.masterdata.data.master.registry.move.combat.ResonanceMoveRegistry;
import com.gameplay.data.masterdata.template.move.combat.resonance.ResonanceMove;
import com.gameplay.data.masterdata.template.move.starnexus.StarNexusMove;

import java.util.Collection;

public class StarNexusMoveRegistry extends MoveRegistry<String, StarNexusMove> {

	/*------------------------------------------------------------------------------------------------------------------
	1.	Constructor																										*/

	private static final StarNexusMoveRegistry INSTANCE = new StarNexusMoveRegistry();

	private StarNexusMoveRegistry() {
		super("StarNexusMoveRegistry", "StarNexusMove", "SNM", StarNexusMove::getMoveId, StarNexusMove::getMoveCode);
	}

	/*------------------------------------------------------------------------------------------------------------------
	2.	Data Registry Mode																								*/

	public static void freeze() {
		INSTANCE.freezeMoveStorage();
	}

	/*------------------------------------------------------------------------------------------------------------------
	3.	Register																										*/

	public static void register(StarNexusMove starNexusMove) {
		INSTANCE.registerMove(starNexusMove);
	}

	/*------------------------------------------------------------------------------------------------------------------
	4.	Search and Getters																								*/

	public static StarNexusMove getById(String moveId) {
		return INSTANCE.getMoveById(moveId);
	}

	public static StarNexusMove getByCode(String moveCode) {
		return INSTANCE.getMoveByCode(moveCode);
	}

	public static Collection<StarNexusMove> getAllResonanceMoves() {
		return INSTANCE.getAllMoves();
	}

	public static int size() {
		return INSTANCE.getMovesSize();
	}

	/*------------------------------------------------------------------------------------------------------------------
	5.	Clear and Reset																											*/

	public static void clear() {
		INSTANCE.clearMoves();
	}

	public static void reset() {
		INSTANCE.resetMoves();
	}

}
