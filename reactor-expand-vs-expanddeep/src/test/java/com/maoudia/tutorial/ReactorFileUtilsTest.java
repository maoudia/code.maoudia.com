package com.maoudia.tutorial;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class ReactorFileUtilsTest {

    @TempDir
    Path root;

    @BeforeEach
    void createTree() throws IOException {
        Files.createDirectories(root.resolve("a/c"));
        Files.createDirectory(root.resolve("b"));
        Files.createFile(root.resolve("a/a1.txt"));
        Files.createFile(root.resolve("a/c/c1.txt"));
        Files.createFile(root.resolve("b/b1.txt"));
    }

    @Test
    void expandEmitsLevelByLevel() {
        StepVerifier.create(names(ReactorFileUtils.expand(root)))
                .expectNext("", "a", "b", "a/a1.txt", "a/c", "b/b1.txt", "a/c/c1.txt")
                .verifyComplete();
    }

    @Test
    void expandDeepEmitsBranchByBranch() {
        StepVerifier.create(names(ReactorFileUtils.expandDeep(root)))
                .expectNext("", "a", "a/a1.txt", "a/c", "a/c/c1.txt", "b", "b/b1.txt")
                .verifyComplete();
    }

    @Test
    void linksAreNotFollowed() throws IOException {
        Files.createSymbolicLink(root.resolve("b/loop"), root);

        StepVerifier.create(names(ReactorFileUtils.expand(root.resolve("b"))))
                .expectNext("b", "b/b1.txt", "b/loop")
                .verifyComplete();
    }

    private Flux<String> names(Flux<Path> paths) {
        return paths.map(path -> root.relativize(path).toString().replace('\\', '/'));
    }
}
