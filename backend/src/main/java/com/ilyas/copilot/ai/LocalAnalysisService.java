package com.ilyas.copilot.ai;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Deterministic keyword analyser: no network, no key, same answer every time. English only.
 * The title counts twice because requesters put the subject there.
 */
public class LocalAnalysisService implements AiAnalysisService {

    static final String NAME = "local-keywords-v1";

    private static final int TITLE_WEIGHT = 2;
    private static final int MINIMUM_CATEGORY_SCORE = 2;

    private final Map<Category, Lexicon> lexicons = new EnumMap<>(Category.class);
    private final PriorityScorer priorities = new PriorityScorer();
    private final Summarizer summarizer = new Summarizer();
    private final DraftTemplates drafts = new DraftTemplates();

    public LocalAnalysisService() {
        for (Category category : Category.values()) {
            lexicons.put(category, Lexicon.forCategory(category));
        }
    }

    @Override
    public AnalysisResult analyse(TicketText ticket) {
        String title = normalise(ticket.title());
        String description = normalise(ticket.description());
        Category category = classify(title, description);
        Priority priority = priorities.score(title + " . " + description, category);
        return new AnalysisResult(
                category,
                priority,
                summarizer.summarise(ticket, lexicons.get(category)),
                drafts.draft(ticket, category, priority),
                NAME);
    }

    private Category classify(String title, String description) {
        Category best = Category.GENERAL;
        int bestScore = MINIMUM_CATEGORY_SCORE - 1;
        for (Map.Entry<Category, Lexicon> entry : lexicons.entrySet()) {
            int score = TITLE_WEIGHT * entry.getValue().score(title) + entry.getValue().score(description);
            if (score > bestScore) {
                best = entry.getKey();
                bestScore = score;
            }
        }
        return best;
    }

    private static String normalise(String text) {
        return text.toLowerCase(Locale.ROOT).replace('’', '\'');
    }
}
