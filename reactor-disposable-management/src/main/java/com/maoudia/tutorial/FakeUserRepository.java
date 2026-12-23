package com.maoudia.tutorial;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * A fake implementation of UserRepository for demonstration purposes.
 */
@Component
public class FakeUserRepository implements UserRepository {
    private static final Random random = new Random();

    /**
     * Searches for users by username.
     *
     * @param username The username to search for.
     * @return A Flux-emitting User objects that match the provided username.
     */
    @Override
    public Flux<User> searchByUsername(String username) {
        // Fake implementation of user search by username
        List<User> users = Arrays.asList(
                new User("user1", "John", "Doe", 30),
                new User("user2", "Jane", "Smith", 25),
                new User("user3", "Alice", "Johnson", 35),
                new User("user4", "Michael", "Brown", 40),
                new User("user5", "Emma", "Wilson", 28)
        );

        // Introduce random latency before emitting each user
        return Flux.fromIterable(users)
                .filter(user -> user.username().startsWith(username)) // Filter users whose usernames start with the provided search term
                .delayElements(Duration.ofMillis(random.nextInt(1000) + 1), Schedulers.boundedElastic()); // Random delay up to 1 second (adjust as needed)
    }
}
