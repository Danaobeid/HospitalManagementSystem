
package org.example.hospitalmanagementsystem.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

    public class DatabaseConnection {

        public static Connection getConnection() throws SQLException {
            String url = System.getenv("HOSPITAL_DB_URL");
            String username = System.getenv("HOSPITAL_DB_USER");
            String password = System.getenv("HOSPITAL_DB_PASSWORD");

            if (url == null || username == null || password == null) {
                throw new SQLException(
                        "Database connection settings are missing."
                );
            }

            return DriverManager.getConnection(url, username, password);
        }
    }

