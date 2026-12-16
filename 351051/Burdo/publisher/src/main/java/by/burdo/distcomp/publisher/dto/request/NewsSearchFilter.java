package by.burdo.distcomp.publisher.dto.request;

import java.util.List;

public record NewsSearchFilter(
        List<String> stickerNames,
        List<Long> stickerIds,
        String editorLogin,
        String title,
        String content) {

    public boolean isEmpty() {
        return isNullOrEmpty(stickerNames) && isNullOrEmpty(stickerIds)
                && editorLogin == null && title == null && content == null;
    }

    private static boolean isNullOrEmpty(List<?> values) {
        return values == null || values.isEmpty();
    }
}
