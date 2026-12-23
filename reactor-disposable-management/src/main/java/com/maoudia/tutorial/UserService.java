package com.maoudia.tutorial;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.Disposables;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

/**
 * Service class for managing user-related operations.
 */
@Service
public class UserService {
    private static final Logger LOGGER = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final Disposable.Swap disposableSwap;

    /**
     * Constructs a UserService with the provided UserRepository.
     *
     * @param userRepository The repository for user data.
     */
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.disposableSwap = Disposables.swap();
    }

    /**
     * Searches for users asynchronously by the given query.
     *
     * @param query The search query.
     * @return A Disposable representing the ongoing search operation.
     */
    public Disposable searchUsers(String query) {
        // Perform the new search asynchronously and log the results
        Disposable nextDisposable = this.userRepository.searchByUsername(query)
                .doOnCancel(() -> LOGGER.warn("User search for '{}' cancelled", query))
                .doOnSubscribe(s -> LOGGER.info("User search for '{}' subscribed: {}", query, UUID.randomUUID()))
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(
                        user -> LOGGER.info("User search '{}' found: {}", query, user.username()),
                        error -> LOGGER.error("Error during User search for '{}'", query, error),
                        () -> LOGGER.info("User search for '{}' completed", query)
                );

        // Atomically set the next Disposable on this container and dispose the previous one (if any).
        disposableSwap.update(nextDisposable);

        return disposableSwap;
    }

    /**
     * Cleans up resources when the service is destroyed.
     */
    @PreDestroy
    public void cleanUp() {
        if (!this.disposableSwap.isDisposed()) {
            this.disposableSwap.dispose();
            LOGGER.info("Disposed of disposableSwap");
        }
    }
}
