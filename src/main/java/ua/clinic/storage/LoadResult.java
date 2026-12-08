package ua.clinic.storage;

import java.util.List;

public record LoadResult(int read, int added, List<Rejection> rejected) {

    public LoadResult {
        rejected = List.copyOf(rejected);
    }
}