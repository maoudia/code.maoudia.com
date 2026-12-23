package com.maoudia.tutorial;

import reactor.core.publisher.Flux;

/**
 * Defines methods for searching users by username.
 */
public interface UserRepository {

    /**
     * Searches for users by username.
     *
     * @param username The username to search for.
     * @return A Flux-emitting User objects that match the provided username.
     */
    Flux<User> searchByUsername(String username);
}
