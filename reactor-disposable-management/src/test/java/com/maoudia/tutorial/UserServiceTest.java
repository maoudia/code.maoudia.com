package com.maoudia.tutorial;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import static org.assertj.core.api.Assertions.assertThat;

class UserServiceTest {

    /** Searches never complete, so only a disposal can end them. */
    private final UserService userService = new UserService(query -> Flux.never());

    @AfterEach
    void tearDown() {
        userService.cleanUp();
    }

    @Test
    @DisplayName("Only the last search stays active")
    void multipleSearchUsersByUsername() {
        Disposable first = current(userService.searchUsers("user5"));
        Disposable second = current(userService.searchUsers("user3"));
        Disposable third = current(userService.searchUsers("user"));

        assertThat(first.isDisposed()).isTrue();
        assertThat(second.isDisposed()).isTrue();
        assertThat(third.isDisposed()).isFalse();
    }

    @Test
    @DisplayName("A search started after clean up is disposed immediately")
    void searchAfterCleanUp() {
        Disposable swap = userService.searchUsers("user1");
        Disposable search = current(swap);

        userService.cleanUp();

        assertThat(swap.isDisposed()).isTrue();
        assertThat(search.isDisposed()).isTrue();
        assertThat(current(userService.searchUsers("user2")).isDisposed()).isTrue();
    }

    @Test
    @DisplayName("Closing the Spring context disposes the running search")
    void contextCloseCleansUp() {
        Disposable swap;
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(Application.class)
                .web(WebApplicationType.NONE).run()) {
            swap = context.getBean(UserService.class).searchUsers("user");
            assertThat(swap.isDisposed()).isFalse();
        }
        assertThat(swap.isDisposed()).isTrue();
    }

    private static Disposable current(Disposable swap) {
        return ((Disposable.Swap) swap).get();
    }
}
