package com.gameplay.data.masterdata.attribute.type;

import java.util.Locale;

public enum TypeEffectiveness {
	NO_EFFECT,
	MOSTLY_INEFFECTIVE,
	NOT_VERY_EFFECTIVE,
	NEUTRAL_EFFECTIVE,
	SUPER_EFFECTIVE,
	EXTREMELY_EFFECTIVE;

	private static final TypeEffectiveness[] TYPE_EFFECTIVENESS = values();

	public int getId() {
		if (this == NO_EFFECT) return -99;
		return ordinal() - 3;
	}

	public static TypeEffectiveness fromId(int id) {
		if (id < -18) return NO_EFFECT;
		else if (id < -2) return MOSTLY_INEFFECTIVE;
		else if (id > 2) return EXTREMELY_EFFECTIVE;
		return TYPE_EFFECTIVENESS[id + 3];
	}

	public static int getEffectivenessId(TypeEffectiveness[]... allTypeEffectivenesses) {
		int id = 0;
		for (TypeEffectiveness[] typeEffectivenesses : allTypeEffectivenesses) {
			for (TypeEffectiveness typeEffectiveness : typeEffectivenesses) {
				id += typeEffectiveness.getId();
			}
		}
		return id;
	}

	public static double getMultiplier(TypeEffectiveness[]... typeEffectiveness) {
		return switch(getEffectivenessId(typeEffectiveness)) {
			case -7	-> 0.25;
			case -6	-> 0.3;
			case -5	-> 0.4;
			case -4	-> 0.5;
			case -3	-> 0.6;
			case -2	-> 0.75;
			case -1	-> 0.8;
			case 0	-> 1.0;
			case 1	-> 1.5;
			case 2	-> 2;
			case 3	-> 2.5;
			case 4	-> 3;
			case 5	-> 3.5;
			case 6	-> 4;
			case 7	-> 4.5;
			default	-> 0.1;
		};
	}
}
