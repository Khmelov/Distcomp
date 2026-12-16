package by.burdo.distcomp.discussion.service;

import by.burdo.distcomp.discussion.config.ModerationProperties;
import by.burdo.distcomp.discussion.model.PostState;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Automatic moderation: a post is declined when one of its words is a stop word.
 */
@Service
public class ModerationService {

    private static final String WORD_SEPARATORS = "[^\\p{L}\\p{N}]+";

    private final Set<String> stopWords;

    public ModerationService(ModerationProperties properties) {
        this.stopWords = properties.stopWords().stream()
                .map(word -> word.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public PostState moderate(String content) {
        boolean hasStopWord = Arrays.stream(content.toLowerCase(Locale.ROOT).split(WORD_SEPARATORS))
                .anyMatch(stopWords::contains);
        return hasStopWord ? PostState.DECLINE : PostState.APPROVE;
    }
}
