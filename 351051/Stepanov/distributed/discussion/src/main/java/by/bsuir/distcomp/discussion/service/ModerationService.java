package by.bsuir.distcomp.discussion.service;

import by.bsuir.distcomp.discussion.entity.NoticeState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Модерация сообщений (Task340).
 *
 * Алгоритм основан на списке стоп-слов: сообщение, содержащее хотя бы одно из них,
 * отклоняется. Проверка выполняется по границам слов, чтобы безобидные слова,
 * содержащие стоп-слово как часть, не приводили к ложному отклонению.
 */
@Service
public class ModerationService {

    private final List<String> stopWords;

    public ModerationService(
            @Value("${discussion.moderation.stop-words:спам,реклама,мошенник,scam,spam}")
            String stopWords) {
        this.stopWords = Arrays.stream(stopWords.split(","))
                .map(String::trim)
                .filter(word -> !word.isEmpty())
                .map(word -> word.toLowerCase(Locale.ROOT))
                .toList();
    }

    public NoticeState moderate(String content) {
        if (content == null || content.isBlank()) {
            return NoticeState.DECLINE;
        }
        String normalized = content.toLowerCase(Locale.ROOT);
        for (String word : stopWords) {
            if (containsWord(normalized, word)) {
                return NoticeState.DECLINE;
            }
        }
        return NoticeState.APPROVE;
    }

    /** Поиск слова по границам, а не как подстроки. */
    public static boolean containsWord(String text, String word) {
        int index = text.indexOf(word);
        while (index >= 0) {
            boolean leftOk = index == 0 || !Character.isLetterOrDigit(text.charAt(index - 1));
            int end = index + word.length();
            boolean rightOk = end >= text.length() || !Character.isLetterOrDigit(text.charAt(end));
            if (leftOk && rightOk) {
                return true;
            }
            index = text.indexOf(word, index + 1);
        }
        return false;
    }

    public List<String> stopWords() {
        return stopWords;
    }
}
