package by.bsuir.distcomp.discussion;

import by.bsuir.distcomp.discussion.entity.NoticeState;
import by.bsuir.distcomp.discussion.service.ModerationService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Тесты алгоритма модерации (Task340). */
class ModerationServiceTest {

    private final ModerationService service =
            new ModerationService("спам,реклама,мошенник,scam,spam");

    @Test
    void approvesCleanNotice() {
        assertEquals(NoticeState.APPROVE, service.moderate("Отличная статья, спасибо автору"));
    }

    @Test
    void declinesNoticeWithStopWord() {
        assertEquals(NoticeState.DECLINE, service.moderate("Это спам, не читайте"));
        assertEquals(NoticeState.DECLINE, service.moderate("SPAM detected here"));
    }

    @Test
    void declinesBlankNotice() {
        assertEquals(NoticeState.DECLINE, service.moderate("   "));
        assertEquals(NoticeState.DECLINE, service.moderate(null));
    }

    @Test
    void doesNotDeclineWordsContainingStopWordAsPart() {
        // «спамяу» и «рекламация» содержат стоп-слово как подстроку, но словами не являются
        assertEquals(NoticeState.APPROVE, service.moderate("подана рекламация на товар"));
        assertEquals(NoticeState.APPROVE, service.moderate("слово спамяу выдумано"));
    }

    @Test
    void wordSearchRespectsBoundaries() {
        assertTrue(ModerationService.containsWord("это спам здесь", "спам"));
        assertTrue(ModerationService.containsWord("спам", "спам"));
        assertFalse(ModerationService.containsWord("рекламация", "реклама"));
        assertFalse(ModerationService.containsWord("антиспамовый", "спам"));
    }

    @Test
    void stopWordsAreNormalized() {
        ModerationService custom = new ModerationService(" Спам , РЕКЛАМА ,, ");
        assertEquals(2, custom.stopWords().size());
        assertTrue(custom.stopWords().contains("спам"));
        assertTrue(custom.stopWords().contains("реклама"));
    }
}
