package com.gameplay.data.masterdata.template.move.starnexus;

import com.gameplay.data.masterdata.attribute.move.MoveCategory;
import com.gameplay.data.masterdata.attribute.move.MoveTag;
import com.gameplay.data.masterdata.attribute.move.MoveTarget;
import com.gameplay.data.masterdata.attribute.move.MoveTier;
import com.gameplay.data.masterdata.attribute.type.PokemonType;
import com.gameplay.data.masterdata.data.master.registry.unit.starpartner.StandbyStarPartnerRegistry;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.pokemon.PokemonMove;
import com.gameplay.data.masterdata.template.unit.type.playable.standby.StandbyStarPartner;
import com.utils.StringUtils;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class StarNexusMove extends Move {

	/*------------------------------------------------------------------------------------------------------------------
	1.	Fields																											*/

	private final String starPartnerId;
	private final PokemonMove movePrototype;
	private final PokemonType moveType;
	private final MoveCategory moveCategory;
	private final int basePower;
	private final MoveTarget moveTarget;
	private final Set<MoveTag> moveTagSet;

	/*------------------------------------------------------------------------------------------------------------------
	2.	Constructor																										*/

	private StarNexusMove(Builder builder) {
		super(builder);
		this.starPartnerId = builder.starPartnerId;
		this.movePrototype = builder.movePrototype;
		this.moveType = builder.moveType;
		this.moveCategory = builder.moveCategory;
		this.basePower = builder.basePower;
		this.moveTarget = builder.moveTarget;
		this.moveTagSet = Collections.unmodifiableSet(EnumSet.copyOf(builder.moveTagSet));
	}

	/*------------------------------------------------------------------------------------------------------------------
	3.	Getters																											*/

	@Override
	public int getMoveIdNo() {
		return Integer.parseInt(getMoveId().substring(getMoveId().length() - 3));
	}

	public StandbyStarPartner getStarPartner() {
		return StandbyStarPartnerRegistry.getStarPartnerById(starPartnerId);
	}

	public PokemonMove getMovePrototype() {
		return movePrototype;
	}

	@Override
	public PokemonType getMoveType() {
		return moveType;
	}

	@Override
	public MoveCategory getMoveCategory() {
		return moveCategory;
	}

	public int getBasePower() {
		return basePower;
	}

	public MoveTarget getMoveTarget() {
		return moveTarget;
	}

	public Set<MoveTag> getMoveTagSet() {
		return moveTagSet;
	}

	public boolean hasTag(MoveTag moveTag) {
		return moveTagSet.contains(moveTag);
	}

	/*------------------------------------------------------------------------------------------------------------------
	4.	Builder																											*/

	public static class Builder extends Move.Builder<Builder> {
		private final String starPartnerId;
		private final PokemonMove movePrototype;
		private final PokemonType moveType;
		private final MoveCategory moveCategory;
		private int basePower;
		private MoveTarget moveTarget;
		private final EnumSet<MoveTag> moveTagSet = EnumSet.noneOf(MoveTag.class);

		public Builder(String starPartnerId, int moveId, String moveCode, PokemonMove movePrototype) {
			super("SNM_" + starPartnerId + movePrototype.getMoveId().substring(3) + String.format("%03d", moveId), moveCode);
			this.starPartnerId = StringUtils.upperSnakeCase(starPartnerId);
			this.movePrototype = movePrototype;
			this.moveType = movePrototype.getMoveType();
			this.moveCategory = movePrototype.getMoveCategory();
		}

		public Builder setBasePower(int basePower) {
			this.basePower = basePower;
			return this;
		}

		public Builder setTarget(String moveTarget) {
			MoveTarget target = MoveTarget.fromCode(moveTarget);
			if (target != null) {
				this.moveTarget = target;
			}
			return this;
		}

		public Builder setTags(List<String> moveTagList) {
			this.moveTagSet.clear();
			if (moveTagList != null) {
				for (String moveTag : moveTagList) {
					MoveTag tag = MoveTag.fromCode(moveTag);
					if (tag != null) {
						this.moveTagSet.add(tag);
					}
				}
			}
			return this;
		}

		@Override
		public StarNexusMove build() {
			return new StarNexusMove(this);
		}
	}
}
