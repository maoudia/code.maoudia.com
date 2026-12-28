package com.maoudia.tutorial;

/**
 * Represents a user record with basic information.
 *
 * @param username The username of the user.
 * @param firstName The first name of the user.
 * @param lastName The last name of the user.
 * @param age The age of the user.
 */
public record User(
        String username,
        String firstName,
        String lastName,
        int age) {}
