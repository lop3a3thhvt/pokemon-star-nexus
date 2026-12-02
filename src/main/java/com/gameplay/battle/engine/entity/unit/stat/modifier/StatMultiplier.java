package com.gameplay.battle.engine.entity.unit.stat.modifier;

import com.gameplay.data.masterdata.attribute.stat.StatType;

import java.util.ArrayList;
import java.util.List;

public class StatMultiplier {

	private final List<Double> statMultiplier = new ArrayList<>();

	public StatMultiplier(double hp, double attack, double defense, double specialAttack, double specialDefense, double speed, double accuracy
	, double evasiveness) {
		this.statMultiplier.addFirst(hp);
		this.statMultiplier.add(1, attack);
		this.statMultiplier.add(2, defense);
		this.statMultiplier.add(3, specialAttack);
		this.statMultiplier.add(4, specialDefense);
		this.statMultiplier.add(5, speed);
		this.statMultiplier.add(6, accuracy);
		this.statMultiplier.add(7, evasiveness);
	}

	public StatMultiplier() {
		this(0, 0, 0, 0, 0, 0, 0, 0);
	}

	public StatMultiplier(List<Double> statMultiplier) {
		this.statMultiplier.addAll(statMultiplier);
	}

	public List<Double> getStatMultiplierList() {
		return statMultiplier;
	}

	public double getStatMultiplier(StatType statType) {
		return statMultiplier.get(statType.ordinal());
	}

	public double getHPMultiplier() {
		return getStatMultiplier(StatType.HP);
	}

	public double getAttackMultiplier() {
		return getStatMultiplier(StatType.ATTACK);
	}

	public double getDefenseMultiplier() {
		return getStatMultiplier(StatType.DEFENSE);
	}

	public double getSpecialAttackMultiplier() {
		return getStatMultiplier(StatType.SPECIAL_ATTACK);
	}

	public double getSpecialDefenseMultiplier() {
		return getStatMultiplier(StatType.SPECIAL_DEFENSE);
	}

	public double getSpeedMultiplier() {
		return getStatMultiplier(StatType.SPEED);
	}

	public double getAccuracyMultiplier() {
		return getStatMultiplier(StatType.ACCURACY);
	}

	public double getEvasivenessMultiplier() {
		return getStatMultiplier(StatType.EVASIVENESS);
	}

	public boolean addStatMultiplier(StatType statType, double addedStatMultiplier) {
		double current = this.statMultiplier.get(statType.ordinal());
		this.statMultiplier.add(statType.ordinal(), current + addedStatMultiplier);
		return true;
	}

	public StatMultiplier copy() {
		return new StatMultiplier(this.statMultiplier);
	}
}
