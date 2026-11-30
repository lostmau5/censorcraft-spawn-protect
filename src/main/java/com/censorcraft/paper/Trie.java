package com.censorcraft.paper;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Case-insensitive multi-pattern matcher.
 * Logic ported from CensorCraft's Trie (MIT, (c) 2025 Erich Boschert).
 */
public final class Trie {

    private static final class Node {
        final Map<Character, Node> children = new HashMap<>();
        boolean end;
    }

    private final Node root = new Node();

    public Trie(Iterable<?> entries) {
        for (Object o : entries) {
            if (o == null) continue;
            String word = o.toString().toLowerCase(Locale.ROOT);
            if (word.isEmpty()) continue;
            Node node = root;
            for (char c : word.toCharArray()) {
                node = node.children.computeIfAbsent(c, k -> new Node());
            }
            node.end = true;
        }
    }

    /** Matches anywhere in the text. Returns null if nothing matched. */
    public Set<String> find(String text, boolean isolateWords) {
        Set<String> result = new LinkedHashSet<>();
        for (int i = 0; i < text.length(); i++) {
            Node node = root;
            StringBuilder found = new StringBuilder();
            for (int j = i; j < text.length(); j++) {
                char c = Character.toLowerCase(text.charAt(j));
                node = node.children.get(c);
                if (node == null) break;
                found.append(c);
                if (node.end) {
                    if (!isolateWords) {
                        result.add(found.toString());
                    } else {
                        boolean prefixOk = i == 0 || !Character.isLetter(text.charAt(i - 1));
                        boolean suffixOk = j + 1 == text.length() || !Character.isLetter(text.charAt(j + 1));
                        if (prefixOk && suffixOk) result.add(found.toString());
                    }
                }
            }
        }
        return result.isEmpty() ? null : result;
    }
}
