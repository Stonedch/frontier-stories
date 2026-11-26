package com.stonedch.frontierstories.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class Markdown {
    private static final Pattern HEADING = Pattern.compile("^ {0,3}#{1,6}[ \\t]+");
    private static final Pattern LIST_ITEM = Pattern.compile("^( {0,3})[-+*][ \\t]+");
    private static final Pattern INLINE = Pattern.compile("`([^`\\n]+)`|\\[([^\\]\\n]+)\\]\\(([^\\s()]+)\\)");

    private Markdown() {}

    public static Document parse(String markdown) {
        String source = markdown.lines().map(Markdown::stripBlockMarkup).collect(Collectors.joining("\n"));
        var links = new ArrayList<Link>();
        var text = new StringBuilder();
        var matcher = INLINE.matcher(source);
        int previous = 0;
        while (matcher.find()) {
            text.append(source, previous, matcher.start());
            String code = matcher.group(1);
            if (code != null) {
                text.append(code);
            } else {
                int start = text.length();
                text.append(matcher.group(2));
                links.add(new Link(start, text.length(), matcher.group(3)));
            }
            previous = matcher.end();
        }
        text.append(source, previous, source.length());
        return new Document(text.toString(), List.copyOf(links));
    }

    private static String stripBlockMarkup(String line) {
        String heading = HEADING.matcher(line).replaceFirst("");
        return LIST_ITEM.matcher(heading).replaceFirst("$1- ");
    }

    public record Document(String text, List<Link> links) {}

    public record Link(int start, int end, String target) {}
}
