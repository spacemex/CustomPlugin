package com.github.spacemex.customplugin.storage;

public enum DatabaseType {
    SQLITE,
    MYSQL,
    MARIADB;

    public boolean isRemote() {
        return this != SQLITE;
    }
}
