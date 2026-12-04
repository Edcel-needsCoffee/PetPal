package com.petpal.model;

/** A client who owns one or more clinic pets. */
public record Client(int clientId, String fullName, String contactNumber, String address, String email) {
}
