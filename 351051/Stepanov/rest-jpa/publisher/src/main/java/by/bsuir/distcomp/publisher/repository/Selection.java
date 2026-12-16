package by.bsuir.distcomp.publisher.repository;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public record Selection(String q, Integer page, Integer size, Sort.Direction sort) {
    public PageRequest request() {
        int n = page == null ? 0 : page;
        int limit = size == null ? 20 : size;
        if (n < 0 || limit < 1 || limit > 100 || (long) n * limit > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("page >= 0, size = 1..100");
        }
        return PageRequest.of(n, limit, sort == null ? Sort.Direction.ASC : sort, "id");
    }
}
