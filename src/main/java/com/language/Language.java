package com.language;

import java.util.Locale;

public enum Language {
	ENG("en", Locale.ENGLISH),
	VIE("vi", Locale.of("vi")),
	JAP("ja", Locale.JAPANESE);

	private final String code;
	private final Locale locale;

	Language(String code, Locale locale) {
		this.code = code;
		this.locale = locale;
	}

	public String getFolder() {
		return code;
	}

	public Locale getLocale() {
		return locale;
	}
}
