package com.ilyas.copilot.ai;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import java.util.regex.Pattern;

/** Scores impact and urgency signals, then maps the score to a priority. */
final class PriorityScorer {

    /** Removed before matching so that "not urgent" does not count as "urgent". */
    private static final Pattern NEGATED =
            Pattern.compile("\\b(?:not|nothing|isn't|is not) (?:very |really )?(?:urgent|blocking|blocked|critical)\\b");

    private static final Lexicon SEVERE = new Lexicon().add(4,
            "security breach, data breach, data loss, lost data, hacked, phishing, ransomware, malware, "
                    + "production is down, system is down, outage, leaked");
    private static final Lexicon WIDE = new Lexicon().add(2,
            "everyone, all users, whole team, entire team, all customers, all of us, nobody can, no one can, "
                    + "company-wide, several colleagues, whole office");
    private static final Lexicon BLOCKING = new Lexicon().add(2,
            "urgent, urgently, asap, immediately, blocked, blocking, cannot work, can't work, deadline, "
                    + "critical, as soon as possible, unable to work");
    private static final Lexicon DEGRADED = new Lexicon().add(1,
            "cannot, can't, unable, fails, failed, error, broken, not working, twice, keeps, today, down");
    private static final Lexicon MINOR = new Lexicon().add(2,
            "no rush, when you have time, whenever, not urgent, not blocking, minor, cosmetic, typo, "
                    + "would be nice, suggestion, just wondering, question, how do i, where can i, "
            + "thank, feedback, small");

    /** A ticket with no signal at all is still a problem somebody took the time to report. */
    private static final int BASE = 1;

    Priority score(String normalisedText, Category category) {
        int minor = MINOR.score(normalisedText);
        String text = NEGATED.matcher(normalisedText).replaceAll(" ");
        int points = BASE + SEVERE.score(text) + WIDE.score(text) + BLOCKING.score(text) + DEGRADED.score(text) - minor;
        if (category == Category.FEATURE_REQUEST) {
            points -= 2;
        }
        return toPriority(points);
    }

    private static Priority toPriority(int points) {
        if (points >= 7) {
            return Priority.CRITICAL;
        }
        if (points >= 4) {
            return Priority.HIGH;
        }
        return points >= 1 ? Priority.MEDIUM : Priority.LOW;
    }
}
