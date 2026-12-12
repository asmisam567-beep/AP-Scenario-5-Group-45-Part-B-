
package my.edu.taylors.ap.scenario.textbooks;

import java.util.Locale;
import java.util.regex.Pattern;

import static my.edu.taylors.ap.scenario.textbooks.TextbookExceptions.ProhibitedItemException;

/**
 * Validates seller-provided listing descriptions against A5 threats.
 */
public class ListingContentValidator {

    private static final Pattern PROHIBITED_ITEMS = Pattern.compile(
            "\\b(photocopied|photocopy|photo[- ]?copied|solution manual|solutions manual|answer key|access code)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern NEGATED_ITEMS = Pattern.compile(
            "\\b(not|no|without|never|does\\s+not\\s+include|doesn't\\s+include|do\\s+not\\s+include|don't\\s+include)\\s+(a\\s+|an\\s+|any\\s+|the\\s+)?(photocopied|photocopy|photo[- ]?copied|solution manual|solutions manual|answer key|access code)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern MISSING_PAGES = Pattern.compile(
            "\\b(missing pages?|pages? (are|were) missing)\\b",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * Rejects descriptions that indicate prohibited textbook materials.
     */
    public void validateProhibitedItems(String sellerMessage)
            throws ProhibitedItemException {

        if (sellerMessage == null || sellerMessage.isBlank()) {
            return;
        }

        String checkedMessage = NEGATED_ITEMS.matcher(sellerMessage)
                .replaceAll(" ");

        var matcher = PROHIBITED_ITEMS.matcher(checkedMessage);

        if (matcher.find()) {
            throw new ProhibitedItemException(matcher.group());
        }
    }

    /**
     * Checks whether the selected condition conflicts with the stated defects.
     */
    public void validateCondition(String condition, String defects)
            throws TextbookExceptions.ConditionMismatchException {

        if (condition == null || condition.isBlank()
                || defects == null || defects.isBlank()) {
            return;
        }

        String grade = condition.trim().toUpperCase(Locale.ROOT);
        String description = defects.toLowerCase(Locale.ROOT);

        // Check missing pages, while avoiding phrases such as "no pages are missing".
        String checkedDescription = description.replaceAll(
                "\\b(no|not|without|never)\\s+(pages?\\s+(are\\s+)?|)missing\\b",
                " "
        );

        boolean missingPages = MISSING_PAGES.matcher(checkedDescription).find();

        boolean seriousDefect =
                missingPages
                        || description.contains("detached cover")
                        || description.contains("water damage")
                        || description.contains("heavy highlighting")
                        || description.contains("heavy notes")
                        || description.contains("pen notes");

        if ((grade.equals("A") || grade.equals("B")) && seriousDefect) {
            throw new TextbookExceptions.ConditionMismatchException(
                    "Grade " + grade + " was selected despite serious defects"
            );
        }

        boolean gradeDMismatch =
                missingPages
                        || description.contains("detached cover")
                        || description.contains("water damage");

        if (grade.equals("C") && gradeDMismatch) {
            throw new TextbookExceptions.ConditionMismatchException(
                    "Grade C requires all pages to be present and the book not to have severe damage"
            );
        }
    }
}
