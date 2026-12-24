package com.ilyas.copilot.ai;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** Extractive summary: the title plus the sentence of the description carrying the most signal. */
final class Summarizer {

    private static final int MAX_LENGTH = 300;

    String summarise(TicketText ticket, Lexicon topic) {
        List<String> sentences = Arrays.stream(ticket.description().split("(?<=[.!?])\\s+|\\R+"))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .toList();
        // Earliest sentence wins a tie: people usually state the problem first.
        String best = IntStream.range(0, sentences.size()).boxed()
                .max(Comparator.<Integer>comparingInt(i -> topic.score(sentences.get(i).toLowerCase(Locale.ROOT)))
                        .thenComparing(Comparator.reverseOrder()))
                .map(sentences::get)
                .orElse("");
        String title = ticket.title().strip();
        String summary = title.matches(".*[.!?]$") ? title + " " + best : title + ". " + best;
        summary = summary.strip();
        return summary.length() <= MAX_LENGTH ? summary : summary.substring(0, MAX_LENGTH - 1).stripTrailing() + "…";
    }
}
