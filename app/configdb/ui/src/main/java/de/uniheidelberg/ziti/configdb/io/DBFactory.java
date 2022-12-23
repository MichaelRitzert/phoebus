package de.uniheidelberg.ziti.configdb.io;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.phoebus.framework.rdb.RDBConnectionPool;

public class DBFactory
{
    private static final int SCHEME_VERSION = 5;

    static public Connection establishConnection() throws Exception
    {
        return establishConnection(false);
    }

    static public Connection establishConnection(final boolean readOnly)
            throws Exception
    {
        // final IPreferencesService prefs = Platform.getPreferencesService();
        // final String login = prefs.getString(Activator.PLUGIN_ID,
        // PreferenceConstants.RDB_USER, Messages.DBFactory_USER_INVALID,
        // null);
        // final String pass = prefs.getString(Activator.PLUGIN_ID,
        // PreferenceConstants.RDB_PASSWORD,
        // Messages.DBFactory_PASSWORD_INVALID, null);
        // final String host = prefs.getString(Activator.PLUGIN_ID,
        // PreferenceConstants.RDB_URL, Messages.DBFactory_URL_NOT_FOUND,
        // null);

        // TODO: actually use it as a pool, i.e. keep it around
        final var pool = new RDBConnectionPool(
                "jdbc:postgresql://sussrv04.ziti.uni-heidelberg.de:5433/configdb",
                "limited", "access");
        final var con = pool.getConnection();

        try (Statement stmt = con.createStatement(); @SuppressWarnings("nls")
        ResultSet rs = stmt.executeQuery(
                "SELECT MAX(version) AS scheme_version FROM scheme_t"))
        {
            if (!rs.next() || (rs.getInt("scheme_version") != SCHEME_VERSION))
            {
                throw new RuntimeException("Incompatible database scheme");
            }
        }
        con.setAutoCommit(false);
        con.setReadOnly(readOnly);
        return con;
    }
}
