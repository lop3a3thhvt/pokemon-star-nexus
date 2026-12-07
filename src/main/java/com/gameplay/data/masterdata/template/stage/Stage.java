package com.gameplay.data.masterdata.template.stage;

import java.util.ArrayList;
import java.util.List;

public class Stage {

	private final String stageId;
	private final List<StageRound> stageRoundList;
	private final double hpThreshold;
	private final String defaultBattleTheme;

	private Stage(Builder builder) {
		this.stageId = builder.stageId;
		this.stageRoundList = builder.stageRoundList;
		this.hpThreshold = builder.hpThreshold;
		this.defaultBattleTheme = builder.defaultBattleTheme;
	}

	public String getStageId() {
		return stageId;
	}

	public List<StageRound> getStageRoundList() {
		return stageRoundList;
	}

	public StageRound getRound(int round) {
		if (round <= 0 || round > stageRoundList.size()) {
			return null;
		}
		return stageRoundList.get(round - 1);
	}

	public double getHpThreshold() {
		return hpThreshold;
	}

	public String getDefaultBattleTheme() {
		return defaultBattleTheme;
	}

	public static class Builder {
		private final String stageId;
		private final List<StageRound> stageRoundList = new ArrayList<>();
		private double hpThreshold = 1.0;
		private final String defaultBattleTheme;

		public Builder(String stageId, String defaultBattleTheme) {
			this.stageId = stageId;
			this.defaultBattleTheme = defaultBattleTheme;
		}

		public Builder addRound(StageRound stageRound) {
			this.stageRoundList.add(stageRound);
			return this;
		}

		public Builder setHPThreshold(double hpThreshold) {
			this.hpThreshold = hpThreshold;
			return this;
		}

		public Stage build() {
			return new Stage(this);
		}
	}
}
