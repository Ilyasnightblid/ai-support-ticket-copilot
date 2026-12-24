package com.ilyas.copilot.ai;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;

/** Reply drafts. They ask for what an agent needs and promise nothing the agent has not decided. */
final class DraftTemplates {

    String draft(TicketText ticket, Category category, Priority priority) {
        String firstName = ticket.requesterName().strip().split("\\s+")[0];
        String urgency = priority == Priority.HIGH || priority == Priority.CRITICAL
                ? "We understand this is urgent and are treating it as a priority. "
                : "";
        return """
                Hello %s,

                Thank you for your message about "%s". %s%s

                Kind regards,
                The support team""".formatted(firstName, ticket.title().strip(), urgency, body(category));
    }

    private static String body(Category category) {
        return switch (category) {
            case ACCOUNT_ACCESS -> "To restore your access, could you confirm the email address of the account "
                    + "and the exact message shown when you try to sign in? Please do not send us your password.";
            case BILLING -> "Could you send us the invoice number and the date of the transaction concerned, "
                    + "so that we can check it with the finance team? Please do not include card numbers.";
            case BUG -> "To reproduce the problem, could you tell us the steps you followed, when it first "
                    + "happened and, if possible, attach a screenshot of the error?";
            case NETWORK -> "Could you tell us where you are connecting from, whether other sites or services "
                    + "work, and roughly when the problem started?";
            case HARDWARE -> "Could you give us the model or asset number of the equipment and tell us whether "
                    + "the problem happens with other cables or another port?";
            case FEATURE_REQUEST -> "We have noted your suggestion. Could you describe how you would use it and "
                    + "how often, so that the product team can assess it?";
            case GENERAL -> "Could you give us a few more details about what you need, so that we can direct "
                    + "your request to the right person?";
        };
    }
}
