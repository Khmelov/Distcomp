package by.burdo.distcomp.model;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class News extends BaseEntity {

    private Long editorId;
    private String title;
    private String content;
    private LocalDateTime created;
    private LocalDateTime modified;
    private final Set<Long> stickerIds = ConcurrentHashMap.newKeySet();

    public Long getEditorId() {
        return editorId;
    }

    public void setEditorId(Long editorId) {
        this.editorId = editorId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public void setCreated(LocalDateTime created) {
        this.created = created;
    }

    public LocalDateTime getModified() {
        return modified;
    }

    public void setModified(LocalDateTime modified) {
        this.modified = modified;
    }

    public Set<Long> getStickerIds() {
        return Set.copyOf(stickerIds);
    }

    public void replaceStickerIds(Set<Long> ids) {
        stickerIds.clear();
        stickerIds.addAll(ids);
    }

    public void removeStickerId(Long stickerId) {
        stickerIds.remove(stickerId);
    }
}
