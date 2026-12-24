package com.ilyas.copilot.ai;

import com.ilyas.copilot.domain.Category;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** A weighted list of terms. Matching is on whole words and tolerates common English endings. */
final class Lexicon {

    private record Term(Pattern pattern, int weight) {
    }

    private final List<Term> terms = new ArrayList<>();

    /** Adds comma-separated words or phrases, all with the same weight. */
    Lexicon add(int weight, String commaSeparated) {
        for (String term : commaSeparated.split(",")) {
            String regex = "\\b" + Pattern.quote(term.strip()) + "(?:s|es|d|ed|ing)?\\b";
            terms.add(new Term(Pattern.compile(regex), weight));
        }
        return this;
    }

    /** Sum of the weights of the terms present; each term counts once. */
    int score(String normalisedText) {
        return terms.stream()
                .filter(t -> t.pattern().matcher(normalisedText).find())
                .mapToInt(Term::weight)
                .sum();
    }

    static Lexicon forCategory(Category category) {
        Lexicon l = new Lexicon();
        return switch (category) {
            case ACCOUNT_ACCESS -> l
                    .add(3, "password, log in, login, sign in, locked out, account locked, two-factor, 2fa, mfa, "
                            + "single sign-on, sso, authentication, verification code")
                    .add(2, "account, access denied, permission, credentials, reset link, unlock, role")
                    .add(1, "access, user, new joiner, deactivate");
            case BILLING -> l
                    .add(3, "invoice, billing, billed, refund, payment, charged, credit card, subscription, vat, receipt")
                    .add(2, "charge, price, pricing, quote, purchase order, debit, renewal, discount")
                    .add(1, "plan, amount, paid, cost");
            case BUG -> l
                    .add(3, "bug, crash, error message, stack trace, 500 error, exception, not working as expected")
                    .add(2, "error, broken, fails, failed, freezes, incorrect, wrong, blank page, does not load, "
                            + "doesn't load, stopped working")
                    .add(1, "button, page, export, report, dashboard, form, application, app, after the update");
            case NETWORK -> l
                    .add(3, "vpn, wifi, wi-fi, network, internet, dns, firewall, proxy, ethernet")
                    .add(2, "connection, connectivity, disconnect, latency, bandwidth, unreachable, offline")
                    .add(1, "connect, slow, server, remote");
            case HARDWARE -> l
                    .add(3, "laptop, monitor, screen, keyboard, mouse, printer, docking station, headset, webcam, "
                            + "battery, charger, hard drive")
                    .add(2, "computer, device, usb, fan, cable, phone, projector, microphone, scanner")
                    .add(1, "broken, noise, overheating, replace, desk");
            case FEATURE_REQUEST -> l
                    .add(3, "feature request, would be nice, would be great, suggestion, could you add, please add, "
                            + "it would help, enhancement, would love")
                    .add(2, "idea, support for, option to, ability to, improve, dark mode, integration")
                    .add(1, "add, new, wish, future");
            case GENERAL -> l;
        };
    }
}
