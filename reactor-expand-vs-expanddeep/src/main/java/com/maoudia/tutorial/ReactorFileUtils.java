package com.maoudia.tutorial;

import reactor.core.publisher.Flux;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Walks a directory tree with Project Reactor.
 */
public final class ReactorFileUtils {

    private ReactorFileUtils() {
    }

    /** Breadth-first: emits a whole level before the next one. */
    public static Flux<Path> expand(Path root) {
        return Flux.just(root).expand(ReactorFileUtils::listPaths);
    }

    /** Depth-first: emits a whole branch before the next one. */
    public static Flux<Path> expandDeep(Path root) {
        return Flux.just(root).expandDeep(ReactorFileUtils::listPaths);
    }

    /** Emits the children of a directory, sorted by name, or nothing when the path is not a directory. */
    public static Flux<Path> listPaths(Path path) {
        // A link to a parent directory would make the traversal endless.
        if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
            return Flux.empty();
        }
        return Flux.using(() -> Files.list(path), children -> Flux.fromStream(children.sorted()), Stream::close);
    }
}
