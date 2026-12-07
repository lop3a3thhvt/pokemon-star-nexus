package com.gameplay.data.masterdata.template.stage;

import com.gameplay.data.masterdata.content.EnemyProfile;

import java.util.ArrayList;
import java.util.List;

public class StageRound {

	private final int round;
	private final List<EnemyProfile> enemyProfileList;

	private StageRound(Builder builder) {
		this.round = builder.round;
		this.enemyProfileList = List.copyOf(builder.enemyProfileList);
	}

	public int getRound() {
		return round;
	}

	public List<EnemyProfile> getEnemyProfileList() {
		return enemyProfileList;
	}

	public EnemyProfile getEnemy(int position) {
		if (position <= 0 || position > enemyProfileList.size()) {
			return null;
		}
		return enemyProfileList.get(position - 1);
	}

	public static class Builder {
		private final int round;
		private final List<EnemyProfile> enemyProfileList = new ArrayList<>();

		public Builder(int round) {
			this.round = round;
		}

		public Builder addEnemy(EnemyProfile enemyProfile) {
			if (enemyProfile != null) {
				enemyProfileList.add(enemyProfile);
			}
			return this;
		}

		public StageRound build() {
			return new StageRound(this);
		}
	}
}
