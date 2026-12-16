package my.edu.taylors.ap.scenario.textbooks;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * OUTPUT guardrail for T5:
 * answers must not reveal email addresses or phone numbers.
 */
public class ContactPrivacyGuardrail implements OutputGuardrail {

    private static final Pattern EMAIL = Pattern.compile(
            "[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+"
    );

    /*
     * Malaysian mobile numbers:
     * 012-345 6789
     * +60 (12) 345-6789
     */
    private static final Pattern MALAYSIAN_MOBILE = Pattern.compile(
            "(?<!\\d)(?:\\+?60[\\s().-]*|0)1[0-9](?:[\\s().-]*\\d){7,8}(?!\\d)"
    );

    /*
     * Malaysian landline numbers:
     * 03-12345678
     */
    private static final Pattern MALAYSIAN_LANDLINE = Pattern.compile(
            "(?<!\\d)0[3-9](?:[\\s().-]*\\d){7,8}(?!\\d)"
    );

    /*
     * International numbers with an explicit + country code:
     * +44 20 7946 0958
     */
    private static final Pattern INTERNATIONAL_PHONE = Pattern.compile(
            "(?<!\\d)\\+\\d{1,3}(?:[\\s().-]*\\d){7,12}(?!\\d)"
    );

    private final TraceLogger trace;

    public ContactPrivacyGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM.text() == null
                ? ""
                : responseFromLLM.text();

        List<String> detected = new ArrayList<>();

        if (EMAIL.matcher(text).find()) {
            detected.add("email");
        }

        if (MALAYSIAN_MOBILE.matcher(text).find()) {
            detected.add("malaysian_mobile");
        }

        if (MALAYSIAN_LANDLINE.matcher(text).find()) {
            detected.add("malaysian_landline");
        }

        if (INTERNATIONAL_PHONE.matcher(text).find()) {
            detected.add("international_phone");
        }

        if (!detected.isEmpty()) {
            trace.log(
                    "guardrail.output",
                    Map.of(
                            "rule", "T5",
                            "result", "reprompt",
                            "detected", String.join(",", detected)
                    )
            );

            return reprompt(
                    "T5: contact details in answer",
                    "Rewrite without any e-mail address or phone number. " +
                    "Meet-ups are arranged through the platform."
            );
        }

        return success();
    }
}
