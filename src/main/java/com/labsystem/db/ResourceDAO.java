package com.labsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ResourceDAO {

    private final Connection connection;

    public ResourceDAO(Connection connection) {
        this.connection = connection;
    }

    public String getResourceStatus(String resourceId) throws SQLException {
        String sql = "SELECT status FROM lab_resources WHERE resource_id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, resourceId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("status");
                }
            }
        }

        return null;
    }
}