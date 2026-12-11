package com.github.spacemex.customplugin.core.database;

import java.sql.Connection;
import java.sql.SQLException;

@FunctionalInterface
public interface SqlTask<T> {

   T execute(Connection connection) throws SQLException;
}
