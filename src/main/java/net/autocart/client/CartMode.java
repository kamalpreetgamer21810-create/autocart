package net.autocart.client;

enum CartMode {
    BOW("bow"),
    BIND("bind");

    private final String commandName;

    CartMode(String commandName) {
        this.commandName = commandName;
    }

    String commandName() {
        return commandName;
    }
}
