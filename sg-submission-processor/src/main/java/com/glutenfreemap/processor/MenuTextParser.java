package com.glutenfreemap.processor;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MenuTextParser {
    private static final Pattern NUMBERED=Pattern.compile("^\\s*\\d+[.)\\-–]\\s*");
    private static final Pattern DASH=Pattern.compile("^(?<name>.+?)\\s*[—–-]\\s+(?<content>.*)$");
    private static final Pattern COLON=Pattern.compile("^(?<name>.+?)\\s*[:：]\\s*(?<content>.*)$");
    private static final Pattern HEADER=Pattern.compile("(?i)^(men[úu]|carta|entrantes|primeros|segundos|postres|bebidas|ingredientes|alergenos|observaciones)\\b.*");
    private static final Pattern INGREDIENTS=Pattern.compile("(?i)(?:^|\\s|\\()(?:ingredientes)\\s*[:：]\\s*([^);；]+)");
    private static final Pattern ALLERGENS=Pattern.compile("(?i)(?:^|\\s|\\()(?:alergenos)\\s*[:：]\\s*([^);；]+)");
    private static final Pattern OBSERVATIONS=Pattern.compile("(?i)(?:^|\\s|\\()(?:observaciones)\\s*[:：]\\s*([^);；]+)");

    public List<DishRequest> parse(String text) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException("Menu text is empty or null");
        List<DishRequest> dishes = text.lines().map(String::trim).filter(l -> !l.isBlank()).map(this::toDish).filter(Objects::nonNull).toList();
        if (dishes.isEmpty()) throw new IllegalArgumentException("Menu format not recognized: no dish lines found");
        return dishes;
    }

    private DishRequest toDish(String line) {
        boolean numbered=NUMBERED.matcher(line).find();
        String raw=NUMBERED.matcher(line).replaceFirst("");
        Matcher dash=DASH.matcher(raw);
        if (dash.matches()) return dish(dash.group("name").trim(), dash.group("content").trim(), true, false);
        Matcher colon=COLON.matcher(raw);
        if (colon.matches()) return dish(colon.group("name").trim(), colon.group("content").trim(), false, true);
        return numbered ? dish(raw, "", false, false) : null;
    }

    private DishRequest dish(String name, String content, boolean fromDash, boolean fromColon) {
        if (name.isBlank() || HEADER.matcher(name).matches()) return null;
        return new DishRequest(name, fromColon ? content : "", fromDash ? ingredientsOf(content) : capture(content, INGREDIENTS), capture(content, ALLERGENS), containsGluten(content), crossContamination(content), capture(content, OBSERVATIONS));
    }

    private String ingredientsOf(String content) { String explicit=capture(content, INGREDIENTS); return explicit.isEmpty() ? content.replaceFirst("\\s*[（(].*$", "") : explicit; }
    private String capture(String content, Pattern pattern) { Matcher m=pattern.matcher(content); return m.find() ? m.group(1).trim() : ""; }
    private String containsGluten(String content) { return content.toLowerCase().contains("contiene gluten") ? "Si" : "No"; }
    private String crossContamination(String content) { return content.matches("(?i).*contaminaci[óo]n cruzada.*") ? "Si" : "No"; }
}
