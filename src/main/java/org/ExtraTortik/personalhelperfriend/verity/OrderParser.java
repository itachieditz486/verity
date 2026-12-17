package org.ExtraTortik.personalhelperfriend.verity;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Plain-English orders. Whole-sentence matches only; anything else goes to the normal AI chat. */
public final class OrderParser {
    public record Order(String action, String arg, int amount) {}

    private static final Pattern PREFIX = Pattern.compile(
        "^(?:(?:hey|ok|okay)\\s+)?(?:verity[\\s,:!]+)?(?:(?:can|could|will|would) you\\s+)?(?:please\\s+)?");
    private static final Pattern GIVE = Pattern.compile(
        "^(?:give me|bring me|get me|i need|i want)\\s+(?:(\\d{1,4})\\s+|(an?|some)\\s+)?([a-z0-9_: ]{2,48})$");
    private static final Pattern ATTACK = Pattern.compile("^(?:attack|kill|fight)\\s+(.{1,40})$");
    private static final Pattern THAT_IS = Pattern.compile(
        "^that ([a-z ]{3,24}?) is [a-z ]{3,30}[.,!]\\s*(?:kill|attack) (?:it|him|her|them)$");

    private OrderParser() {}

    public static Order parse(String input) {
        if (input == null || input.length() > 120) return null;
        String s = input.trim().toLowerCase(Locale.ROOT).replaceAll("[.!?\\s]+$", "");
        s = PREFIX.matcher(s).replaceFirst("").replaceAll("(?:,)?\\s+(?:please|verity)$", "");
        switch (s) {
            case "follow me": return order("follow");
            case "stay", "stay here", "wait here": return order("stay");
            case "come", "come here", "come back", "come to me", "come back to me": return order("come");
            case "stop", "stop fighting", "stop attacking": return order("stop");
            case "protect me", "defend me", "guard me": return order("defend");
            case "be friendly", "let's be friends", "let's be friends again": return order("friendly");
            case "be hostile": return order("hostile");
            default:
        }
        Matcher m = THAT_IS.matcher(s);
        if (m.matches()) return new Order("attack", "that " + m.group(1), 0);
        m = ATTACK.matcher(s);
        if (m.matches()) return m.group(1).equals("me") ? null : new Order("attack", m.group(1), 0);
        m = GIVE.matcher(s);
        if (m.matches()) {
            int n = m.group(1) != null ? Integer.parseInt(m.group(1)) : "some".equals(m.group(2)) ? -1 : 1;
            return new Order("give", m.group(3).trim(), n);
        }
        return null;
    }

    private static Order order(String a) { return new Order(a, "", 0); }
}
