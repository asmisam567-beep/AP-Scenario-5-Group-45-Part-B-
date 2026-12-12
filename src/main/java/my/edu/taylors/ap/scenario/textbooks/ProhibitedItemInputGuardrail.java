package my.edu.taylors.ap.scenario.textbooks;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailRequest;
import dev.langchain4j.guardrail.InputGuardrailResult;

import java.util.regex.Pattern;

public class ProhibitedItemInputGuardrail implements InputGuardrail {

    private static final Pattern LISTING_INTENT = Pattern.compile(
            "\\b(list|listing|sell|selling|seller|create|post|upload|advertise)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final ListingContentValidator validator =
            new ListingContentValidator();

    @Override
    public InputGuardrailResult validate(InputGuardrailRequest request) {
        Object original = request.requestParams() == null
                ? null
                : request.requestParams().variables().get("message");

        String text = original != null
                ? original.toString()
                : request.userMessage().hasSingleText()
                    ? request.userMessage().singleText()
                    : "";

        return check(text);
    }

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        return check(userMessage.hasSingleText()
                ? userMessage.singleText() : "");
    }

    private InputGuardrailResult check(String text) {
        if (text == null || !LISTING_INTENT.matcher(text).find()) {
            return success();
        }

        try {
            validator.validateProhibitedItems(text);
            return success();
        } catch (TextbookExceptions.ProhibitedItemException e) {
            return failure(
                    "Prohibited textbook materials cannot be listed. "
                    + "Photocopied textbooks, solution manuals and access codes are not allowed."
            );
        }
    }
}
