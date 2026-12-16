package by.burdo.distcomp.discussion.service;

import by.burdo.distcomp.discussion.config.ModerationProperties;
import by.burdo.distcomp.discussion.model.PostState;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ModerationServiceTest {

    private final ModerationService moderationService =
            new ModerationService(new ModerationProperties(List.of(" spam", "Казино ")));

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Nice news, thank you      | APPROVE",
            "Buy SPAM now!             | DECLINE",
            "лучшее казино города      | DECLINE",
            "spammer is not a stop word | APPROVE"
    })
    void declinesContentWithStopWords(String content, PostState expected) {
        assertThat(moderationService.moderate(content)).isEqualTo(expected);
    }
}
