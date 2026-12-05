package com.gameplay.data.play.save.data.codec.full.detail;

import com.gameplay.battle.engine.entity.unit.stat.modifier.StatModifier;

import java.util.Properties;

public interface StatModifierCodec {

	StatModifierCodec NONE = new StatModifierCodec() {
		@Override
		public void write(StatModifier statModifier, Properties properties, String prefix) {}

		@Override
		public void read(StatModifier statModifier, Properties properties, String prefix) {}
	};

	void write(StatModifier statModifier, Properties properties, String prefix);

	void read(StatModifier statModifier, Properties properties, String prefix);
}
