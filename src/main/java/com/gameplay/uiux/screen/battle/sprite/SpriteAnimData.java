package com.gameplay.uiux.screen.battle.sprite;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//	Dữ liệu AnimData.xml (định dạng sprite PMD): kích thước khung, thời lượng từng khung (tick 1/60 giây), các khung Rush / Hit / Return
public final class SpriteAnimData {

	/*------------------------------------------------------------------------------------------------------------------
	.	Anim																											*/

	//	sheet: tên file ảnh (Strike dùng lại ảnh của Attack); rush / hit / return = -1 nếu anim không có
	public record Anim(String name, String sheet, int frameWidth, int frameHeight, List<Integer> durations,
					   int rushFrame, int hitFrame, int returnFrame) {

		public int frameCount() {
			return durations.size();
		}

		public int totalTicks() {
			return durations.stream().mapToInt(Integer::intValue).sum();
		}

		//	Tick bắt đầu của khung index
		public int startTickOf(int index) {
			int tick = 0;
			for (int i = 0; i < index && i < durations.size(); i++) {
				tick += durations.get(i);
			}
			return tick;
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Map<String, Anim> anims;

	private SpriteAnimData(Map<String, Anim> anims) {
		this.anims = anims;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Parse																											*/

	public static SpriteAnimData parse(InputStream in) throws Exception {
		Element root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in).getDocumentElement();
		NodeList nodes = root.getElementsByTagName("Anim");

		Map<String, Element> raw = new HashMap<>();
		List<String> order = new ArrayList<>();
		for (int i = 0; i < nodes.getLength(); i++) {
			Element element = (Element) nodes.item(i);
			String name = text(element, "Name");
			raw.put(name, element);
			order.add(name);
		}

		Map<String, Anim> result = new HashMap<>();
		for (String name : order) {
			Element element = raw.get(name);
			String copyOf = text(element, "CopyOf");
			Element source = (copyOf != null && raw.containsKey(copyOf)) ? raw.get(copyOf) : element;
			String sheet = (copyOf != null && raw.containsKey(copyOf)) ? copyOf : name;

			List<Integer> durations = new ArrayList<>();
			NodeList list = source.getElementsByTagName("Duration");
			for (int i = 0; i < list.getLength(); i++) {
				durations.add(Integer.parseInt(list.item(i).getTextContent().trim()));
			}

			result.put(name, new Anim(name, sheet, number(source, "FrameWidth", 0), number(source, "FrameHeight", 0),
					List.copyOf(durations), number(source, "RushFrame", -1), number(source, "HitFrame", -1), number(source, "ReturnFrame", -1)));
		}
		return new SpriteAnimData(result);
	}

	private static String text(Element parent, String tag) {
		NodeList list = parent.getElementsByTagName(tag);
		return (list.getLength() == 0) ? null : list.item(0).getTextContent().trim();
	}

	private static int number(Element parent, String tag, int fallback) {
		String value = text(parent, tag);
		return (value == null) ? fallback : Integer.parseInt(value);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Lookup																											*/

	//	null nếu bộ sprite không có anim này
	public Anim get(String name) {
		return anims.get(name);
	}
}
