package net.runelite.client.plugins.microbot.accountselector;

import lombok.Getter;
import java.util.Objects;

@Getter
public class AccountCredentials {
    private final String username;
    private final String password;

    public AccountCredentials(String username, String password) {
        this.username = Objects.requireNonNull(username);
        this.password = Objects.requireNonNull(password);
    }
}