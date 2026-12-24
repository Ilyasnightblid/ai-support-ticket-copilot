package com.ilyas.copilot.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Measures the local analyser on the labelled tickets and writes target/evaluation-report.md.
 * The floors only catch regressions; the report holds the real numbers.
 */
class LocalAnalyserEvaluationTest {

    private record Sample(String title, String description, Category category, Priority priority) {
    }

    private record Score(int total, int category, int priority, int priorityWithinOne) {

        String row(String name) {
            return String.format(Locale.ROOT, "| %s | %d | %.1f%% | %.1f%% | %.1f%% |%n", name, total,
                    percent(category), percent(priority), percent(priorityWithinOne));
        }

        double percent(int hits) {
            return 100.0 * hits / total;
        }
    }

    private final LocalAnalysisService analyser = new LocalAnalysisService();

    @Test
    void reportsAccuracyOnBothSplits() throws IOException {
        List<Sample> dev = load("dev");
        List<Sample> holdout = load("holdout");
        assertThat(dev.size() + holdout.size()).isGreaterThanOrEqualTo(120);

        StringBuilder mistakes = new StringBuilder();
        Map<Category, int[]> perCategory = new EnumMap<>(Category.class);
        Score devScore = evaluate(dev, new EnumMap<>(Category.class), new StringBuilder());
        Score holdoutScore = evaluate(holdout, perCategory, mistakes);

        StringBuilder report = new StringBuilder("""
                | Split | Tickets | Category accuracy | Priority accuracy (exact) | Priority within one level |
                |---|---|---|---|---|
                """);
        report.append(devScore.row("dev (used for tuning)"));
        report.append(holdoutScore.row("holdout (never tuned on)"));
        report.append(String.format(Locale.ROOT,
                "%nTrivial baselines on the holdout: most frequent category %.1f%%, always MEDIUM %.1f%%.%n",
                share(holdout, mostFrequentCategory(holdout)),
                share(holdout, s -> s.priority() == Priority.MEDIUM)));
        report.append("\nHoldout category accuracy by class:\n\n| Category | Correct | Tickets |\n|---|---|---|\n");
        perCategory.forEach((c, n) -> report.append("| %s | %d | %d |%n".formatted(c, n[0], n[1])));
        report.append("\nHoldout mistakes:\n\n").append(mistakes);
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target", "evaluation-report.md"), report);
        System.out.println(report);

        assertThat(devScore.percent(devScore.category())).isGreaterThanOrEqualTo(90);
        assertThat(holdoutScore.percent(holdoutScore.category())).isGreaterThanOrEqualTo(55);
        assertThat(holdoutScore.percent(holdoutScore.priorityWithinOne())).isGreaterThanOrEqualTo(90);
    }

    private static Predicate<Sample> mostFrequentCategory(List<Sample> samples) {
        Category top = samples.stream()
                .collect(Collectors.groupingBy(Sample::category, Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
        return s -> s.category() == top;
    }

    private static double share(List<Sample> samples, Predicate<Sample> predicate) {
        return 100.0 * samples.stream().filter(predicate).count() / samples.size();
    }

    private Score evaluate(List<Sample> samples, Map<Category, int[]> perCategory, StringBuilder mistakes) {
        int category = 0;
        int priority = 0;
        int withinOne = 0;
        for (Sample s : samples) {
            AnalysisResult result = analyser.analyse(new TicketText(s.title(), s.description(), "Test User"));
            boolean categoryHit = result.category() == s.category();
            boolean priorityHit = result.priority() == s.priority();
            category += categoryHit ? 1 : 0;
            priority += priorityHit ? 1 : 0;
            withinOne += Math.abs(result.priority().ordinal() - s.priority().ordinal()) <= 1 ? 1 : 0;
            int[] counts = perCategory.computeIfAbsent(s.category(), c -> new int[2]);
            counts[0] += categoryHit ? 1 : 0;
            counts[1]++;
            if (!categoryHit || !priorityHit) {
                mistakes.append("- \"%s\": expected %s/%s, got %s/%s%n".formatted(s.title(), s.category(),
                        s.priority(), result.category(), result.priority()));
            }
        }
        return new Score(samples.size(), category, priority, withinOne);
    }

    private List<Sample> load(String split) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        List<Sample> samples = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                getClass().getResourceAsStream("/evaluation/" + split + ".jsonl")), StandardCharsets.UTF_8))) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                samples.add(mapper.readValue(line, Sample.class));
            }
        }
        return samples;
    }
}
