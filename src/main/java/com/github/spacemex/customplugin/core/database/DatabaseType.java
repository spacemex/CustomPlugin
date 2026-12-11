package com.github.spacemex.customplugin.core.database;

public enum DatabaseType {
    SQLITE,
    MYSQL,
    MARIADB;

    public boolean isRemote() {
        return this != SQLITE;
    }
}
