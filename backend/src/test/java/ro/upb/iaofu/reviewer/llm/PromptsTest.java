package ro.upb.iaofu.reviewer.llm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The generator's rules that the evaluation depends on stay in the system prompt. */
class PromptsTest {

    @Test
    void theTypeFollowsTheGroupOfTheFailedTests() {
        assertThat(Prompts.OBSERVATIONS)
                .contains("alege tipul după grupul testelor picate")
                .contains("`correctness`: rezultat greșit, iar cel puțin un test `basic` pică")
                .contains("testele `basic` trec și pică doar teste `edge`")
                .contains("`efficiency`: inputurile mari depășesc limita de timp (timeout)")
                .contains("Un răspuns greșit pe un input mare e o problemă de corectitudine");
    }

    @Test
    void theLineIsTheCauseNotTheSymptom() {
        assertThat(Prompts.OBSERVATIONS)
                .contains("linia pe care studentul trebuie să o schimbe, nu cea unde se vede efectul")
                .contains("dă linia existentă lângă care trebuie adăugată");
    }

    @Test
    void everyFailedTestIsExplained() {
        assertThat(Prompts.OBSERVATIONS)
                .contains("fiecare test picat e explicat de cel puțin o observație")
                .contains("propune și o observație `efficiency`, chiar dacă alte teste pică din alt motiv");
    }

    @Test
    void theGroupsTheRulesReferToAreTheOnesThePromptShows() {
        // ObservationPrompt writes every failed test as "id (group)"; these are the groups it can show.
        assertThat(Prompts.OBSERVATIONS).contains("`basic`").contains("`edge`").contains("`large`");
    }
}
