package by.bsuir.task310.cache;

public enum CacheRegion {
    USER("user"), ISSUE("issue"), TAG("tag"), POST("post");

    private final String prefix;

    CacheRegion(String name) {
        this.prefix = "task350:" + name;
    }

    public String generationKey() {
        return prefix + ":generation";
    }

    public String itemKey(long id) {
        return prefix + ":id:" + id;
    }

    public String collectionKey() {
        return prefix + ":all:id-asc";
    }
}
