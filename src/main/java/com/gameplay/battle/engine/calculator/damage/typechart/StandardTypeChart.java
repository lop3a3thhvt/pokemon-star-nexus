package com.gameplay.battle.engine.calculator.damage.typechart;

import com.gameplay.data.masterdata.attribute.type.PokemonType;
import com.gameplay.data.masterdata.attribute.type.TypeEffectiveness;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

public class StandardTypeChart implements TypeChart {

	private static final int IM = -999, NV = -1, CS = 0, SP = 1;
	private static final int[][] TYPE_CHART = {
		//			???	NOR	FIG	FLY	POI	GRO	ROC	BUG	GHO	STE	FIR	WAT	GRA	ELE	PSY	ICE	DRA	DAR	FAI
		/*???*/	{	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS	},
		/*NOR*/	{	CS,	CS,	CS,	CS,	CS,	CS,	NV,	CS,	IM,	NV,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS	},
		/*FIG*/	{	CS,	SP,	CS,	NV,	NV,	CS,	SP,	NV,	IM,	SP,	CS,	CS,	CS,	CS,	NV,	SP,	CS,	SP,	NV	},
		/*FLY*/	{	CS,	CS,	SP,	CS,	CS,	CS,	NV,	SP,	CS,	NV,	CS,	CS,	SP,	NV,	CS,	CS,	CS,	CS,	CS	},
		/*POI*/	{	CS,	CS,	CS,	CS,	NV,	NV,	NV,	CS,	NV,	IM,	CS,	CS,	SP,	CS,	CS,	CS,	CS,	CS,	SP	},
		/*GRO*/	{	CS,	CS,	CS,	IM,	SP,	CS,	SP,	NV,	CS,	SP,	SP,	CS,	NV,	SP,	CS,	CS,	CS,	CS,	CS	},
		/*ROC*/	{	CS,	CS,	NV,	SP,	CS,	NV,	CS,	SP,	CS,	NV,	SP,	CS,	CS,	CS,	CS,	SP,	CS,	CS,	CS	},
		/*BUG*/	{	CS,	CS,	NV,	NV,	NV,	CS,	CS,	CS,	NV,	NV,	NV,	CS,	SP,	CS,	SP,	CS,	CS,	SP,	NV	},
		/*GHO*/	{	CS,	IM,	CS,	CS,	CS,	CS,	CS,	CS,	SP,	CS,	CS,	CS,	CS,	CS,	SP,	CS,	CS,	NV,	CS	},
		/*STE*/	{	CS,	CS,	CS,	CS,	CS,	CS,	SP,	CS,	CS,	NV,	NV,	NV,	CS,	NV,	CS,	SP,	CS,	CS,	SP	},
		/*FIR*/	{	CS,	CS,	CS,	CS,	CS,	CS,	NV,	SP,	CS,	SP,	NV,	NV,	SP,	CS,	CS,	SP,	NV,	CS,	CS	},
		/*WAT*/	{	CS,	CS,	CS,	CS,	CS,	SP,	SP,	CS,	CS,	CS,	SP,	NV,	NV,	CS,	CS,	CS,	NV,	CS,	CS	},
		/*GRA*/	{	CS,	CS,	CS,	NV,	NV,	SP,	SP,	NV,	CS,	NV,	NV,	SP,	NV,	CS,	CS,	CS,	NV,	CS,	CS	},
		/*ELE*/	{	CS,	CS,	CS,	SP,	CS,	IM,	CS,	CS,	CS,	CS,	CS,	SP,	NV,	NV,	CS,	CS,	NV,	CS,	CS	},
		/*PSY*/	{	CS,	CS,	SP,	CS,	SP,	CS,	CS,	CS,	CS,	NV,	CS,	CS,	CS,	CS,	NV,	CS,	CS,	IM,	CS	},
		/*ICE*/	{	CS,	CS,	CS,	SP,	CS,	SP,	CS,	CS,	CS,	NV,	NV,	NV,	SP,	CS,	CS,	NV,	SP,	CS,	CS	},
		/*DRA*/	{	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	CS,	NV,	CS,	CS,	CS,	CS,	CS,	CS,	SP,	CS,	IM	},
		/*DAR*/	{	CS,	CS,	NV,	CS,	CS,	CS,	CS,	CS,	SP,	CS,	CS,	CS,	CS,	CS,	SP,	CS,	CS,	NV,	NV	},
		/*FAI*/	{	CS,	CS,	SP,	CS,	NV,	CS,	CS,	CS,	CS,	NV,	NV,	CS,	CS,	CS,	CS,	CS,	SP,	SP,	CS	}
	};

	public static final StandardTypeChart INSTANCE = new StandardTypeChart();

	private final Map<PokemonType, Map<PokemonType, TypeEffectiveness>> chart = new EnumMap<>(PokemonType.class);

	private StandardTypeChart() {
		if (TYPE_CHART.length != PokemonType.values().length - 1) {
			throw new IllegalStateException("TYPE_CHART has " + TYPE_CHART.length + " rows, ORDER has " + PokemonType.values().length);
		}

		PokemonType[] ORDER = Arrays.copyOf(PokemonType.values(), Math.min(19, PokemonType.values().length));

		for (int row = 0; row < ORDER.length; row++) {
			if (TYPE_CHART[row].length != ORDER.length) {
				throw new IllegalStateException("TYPE_CHART row " + ORDER[row] + " has " + TYPE_CHART[row].length + " columns");
			}

			Map<PokemonType, TypeEffectiveness> line = new EnumMap<>(PokemonType.class);
			for (int column = 0; column < ORDER.length; column++) {
				line.put(ORDER[column], TypeEffectiveness.fromId(TYPE_CHART[row][column]));
			}
			chart.put(ORDER[row], line);
		}
	}

	@Override
	public TypeEffectiveness getTypeEffectiveness(PokemonType attackType, PokemonType defendType) {
		Map<PokemonType, TypeEffectiveness> line = (attackType == null) ? null : chart.get(attackType);
		TypeEffectiveness value = (line == null || defendType == null) ? null : line.get(defendType);
		return (value == null) ? TypeEffectiveness.NEUTRAL_EFFECTIVE : value;
	}
}
